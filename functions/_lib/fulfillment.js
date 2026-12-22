import { PAID_PLANS, writeAuditLog } from "./membership.js";

const DAY_MS = 86400000;
const PLAN_DAYS = { monthly: 30, yearly: 365 };

/**
 * Single server-side fulfilment path for every payment channel
 * (Stripe, Google Play, redeem codes, approved manual transfers).
 * Stacks time on top of a still-active membership and never downgrades lifetime.
 */
export function computeNextExpiry({ planCode, currentPlan, currentStatus, currentExpiresAt, now }) {
  if (planCode === "lifetime") return null;
  const days = PLAN_DAYS[planCode];
  if (!days) throw new Error("Unsupported plan for fulfilment.");
  const currentMs = currentExpiresAt ? Date.parse(currentExpiresAt) : NaN;
  const stillActive = currentStatus === "active" && currentPlan !== "free" && Number.isFinite(currentMs) && currentMs > now.getTime();
  const base = stillActive ? currentMs : now.getTime();
  return new Date(base + days * DAY_MS).toISOString();
}

export async function grantMembership(db, params, nowDate = new Date()) {
  const { uid, planCode, source, channel, reference, explicitExpiresAt } = params;
  if (!PAID_PLANS.includes(planCode)) return { ok: false, status: 400, error: "Invalid plan." };
  const allowedSources = ["payment_webhook", "promo", "admin_manual"];
  if (!allowedSources.includes(source)) return { ok: false, status: 500, error: "Invalid membership source." };
  const nowIso = nowDate.toISOString();

  await db
    .prepare(`INSERT OR IGNORE INTO memberships (uid, plan_code, status, source, updated_at, updated_by) VALUES (?, 'free', 'free', 'system', ?, 'system')`)
    .bind(uid, nowIso)
    .run();
  const current = await db.prepare("SELECT * FROM memberships WHERE uid = ?").bind(uid).first();
  const prevPlan = current?.plan_code || "free";
  const prevStatus = current?.status || "free";
  const prevExpires = current?.expires_at || null;

  // A lifetime membership is never replaced by a time-limited one.
  if (prevPlan === "lifetime" && prevStatus === "active" && planCode !== "lifetime") {
    return { ok: true, unchanged: true, planCode: "lifetime", expiresAt: null };
  }

  let nextExpiry = null;
  if (planCode !== "lifetime") {
    const explicitMs = explicitExpiresAt ? Date.parse(explicitExpiresAt) : NaN;
    const currentMs = prevExpires ? Date.parse(prevExpires) : NaN;
    const keepCurrent = prevStatus === "active" && Number.isFinite(currentMs) && currentMs > nowDate.getTime();
    nextExpiry = Number.isFinite(explicitMs)
      ? new Date(keepCurrent ? Math.max(explicitMs, currentMs) : explicitMs).toISOString()
      : computeNextExpiry({ planCode, currentPlan: prevPlan, currentStatus: prevStatus, currentExpiresAt: prevExpires, now: nowDate });
  }

  await db
    .prepare(
      `UPDATE memberships
       SET plan_code = ?, status = 'active', source = ?, started_at = COALESCE(CASE WHEN status = 'active' THEN started_at END, ?),
           expires_at = ?, revoked_at = NULL, revoked_reason = NULL, updated_at = ?, updated_by = ?, note = ?
       WHERE uid = ?`
    )
    .bind(planCode, source, nowIso, nextExpiry, nowIso, channel, String(reference || "").slice(0, 200), uid)
    .run();

  await writeAuditLog(db, {
    targetUid: uid,
    actorUid: channel,
    actorRole: source === "payment_webhook" ? "webhook" : "system",
    action: "grant",
    previousPlan: prevPlan,
    newPlan: planCode,
    previousStatus: prevStatus,
    newStatus: "active",
    previousExpiresAt: prevExpires,
    newExpiresAt: nextExpiry,
    reason: `Fulfilled via ${channel}`,
    metadata: { channel, reference: String(reference || "").slice(0, 120) },
    createdAt: nowIso
  });
  return { ok: true, planCode, expiresAt: nextExpiry };
}
