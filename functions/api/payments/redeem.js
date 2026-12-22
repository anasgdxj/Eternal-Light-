import { publicJsonResponse, publicOptionsResponse, verifyFirebaseUser } from "../../_lib/admin.js";
import { syncAndReadMembership } from "../../_lib/membership.js";
import { grantMembership } from "../../_lib/fulfillment.js";
import { hashCode, normalizeCode } from "../../_lib/codes.js";

const M = "POST, OPTIONS";
const MAX_FAILED_PER_HOUR = 8;

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, M);
}

export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "الخدمة غير متاحة." }, 503, M);
  if (env.REDEEM_CODES_ENABLED === "false") return publicJsonResponse(request, { ok: false, code: "REDEEM_DISABLED", error: "أكواد التفعيل غير متاحة حالياً." }, 503, M);

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, M);

  let payload = {};
  try { payload = await request.json(); } catch (_) {}
  const normalized = normalizeCode(payload?.code);
  if (normalized.length < 12 || normalized.length > 24) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_CODE", error: "صيغة الكود غير صحيحة." }, 400, M);
  }

  const db = env.SITE_DB;
  const now = new Date();
  const nowIso = now.toISOString();
  try {
    await syncAndReadMembership(db, auth, now);

    const since = new Date(now.getTime() - 3600_000).toISOString();
    const attempts = await db.prepare("SELECT COUNT(*) AS n FROM redeem_attempts WHERE uid = ? AND created_at > ?").bind(auth.uid, since).first();
    if (Number(attempts?.n || 0) >= MAX_FAILED_PER_HOUR) {
      return publicJsonResponse(request, { ok: false, code: "TOO_MANY_ATTEMPTS", error: "محاولات كثيرة. حاول لاحقاً بعد ساعة." }, 429, M);
    }

    const fail = async (status, code, error) => {
      await db.prepare("INSERT INTO redeem_attempts (id, uid, created_at) VALUES (?, ?, ?)").bind(crypto.randomUUID(), auth.uid, nowIso).run();
      return publicJsonResponse(request, { ok: false, code, error }, status, M);
    };

    const hash = await hashCode(normalized);
    const row = await db.prepare("SELECT * FROM redeem_codes WHERE code_hash = ?").bind(hash).first();
    if (!row || Number(row.is_active) !== 1) return await fail(404, "CODE_NOT_FOUND", "الكود غير صحيح أو غير فعّال.");
    if (row.expires_at && Date.parse(row.expires_at) <= now.getTime()) return await fail(410, "CODE_EXPIRED", "انتهت صلاحية هذا الكود.");

    const already = await db.prepare("SELECT 1 AS x FROM redeem_redemptions WHERE code_hash = ? AND uid = ?").bind(hash, auth.uid).first();
    if (already) return await fail(409, "CODE_ALREADY_USED", "استخدمت هذا الكود من قبل.");

    // Reserve one use atomically; the WHERE guard prevents over-redemption under concurrency.
    const reserve = await db
      .prepare("UPDATE redeem_codes SET used_count = used_count + 1 WHERE code_hash = ? AND is_active = 1 AND used_count < max_uses")
      .bind(hash)
      .run();
    if (!reserve?.meta?.changes) return await fail(409, "CODE_EXHAUSTED", "تم استهلاك هذا الكود بالكامل.");

    try {
      await db.prepare("INSERT INTO redeem_redemptions (code_hash, uid, redeemed_at) VALUES (?, ?, ?)").bind(hash, auth.uid, nowIso).run();
    } catch (_) {
      await db.prepare("UPDATE redeem_codes SET used_count = used_count - 1 WHERE code_hash = ? AND used_count > 0").bind(hash).run();
      return await fail(409, "CODE_ALREADY_USED", "استخدمت هذا الكود من قبل.");
    }

    let explicitExpiresAt;
    if (row.plan_code !== "lifetime" && row.duration_days) {
      const cur = await db.prepare("SELECT plan_code, status, expires_at FROM memberships WHERE uid = ?").bind(auth.uid).first();
      const curMs = cur?.status === "active" && cur?.expires_at ? Date.parse(cur.expires_at) : NaN;
      const base = Number.isFinite(curMs) && curMs > now.getTime() ? curMs : now.getTime();
      explicitExpiresAt = new Date(base + Number(row.duration_days) * 86400000).toISOString();
    }
    const granted = await grantMembership(db, { uid: auth.uid, planCode: row.plan_code, source: "promo", channel: "redeem_code", reference: hash.slice(0, 12), explicitExpiresAt }, now);
    if (!granted.ok) return publicJsonResponse(request, { ok: false, error: "تعذر تفعيل الكود." }, 500, M);

    const { effective } = await syncAndReadMembership(db, auth, now);
    return publicJsonResponse(request, { ok: true, membership: effective, plan: row.plan_code }, 200, M);
  } catch (error) {
    console.error("Redeem failed.", error);
    return publicJsonResponse(request, { error: "تعذر تفعيل الكود." }, 503, M);
  }
}
