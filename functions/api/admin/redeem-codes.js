import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";
import { generateCode, hashCode } from "../../_lib/codes.js";
import { PAID_PLANS } from "../../_lib/membership.js";

const M = "GET, POST, OPTIONS";

export function onRequestOptions({ request }) {
  return optionsResponse(request, M);
}

/** Lists code batches (hashes are never reversible; only counters are returned). */
export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل." }, admin.status, M);
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة البيانات غير متاحة." }, 503, M);
  const rows = await env.SITE_DB
    .prepare("SELECT substr(code_hash, 1, 8) AS id, plan_code, duration_days, max_uses, used_count, is_active, expires_at, note, created_at FROM redeem_codes ORDER BY created_at DESC LIMIT 200")
    .all();
  return jsonResponse(request, { codes: rows.results || [] }, 200, M);
}

/** Creates 1–100 single-purpose codes. The plaintext codes are returned exactly once. */
export async function onRequestPost({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل." }, admin.status, M);
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة البيانات غير متاحة." }, 503, M);

  let p = {};
  try { p = await request.json(); } catch (_) {}
  const planCode = String(p.planCode || "");
  const count = Math.min(100, Math.max(1, Number(p.count) || 1));
  const maxUses = Math.min(100000, Math.max(1, Number(p.maxUses) || 1));
  const days = p.durationDays === undefined || p.durationDays === null ? null : Number(p.durationDays);
  if (!PAID_PLANS.includes(planCode)) return jsonResponse(request, { error: "خطة غير صالحة." }, 400, M);
  if (planCode !== "lifetime" && days !== null && (!Number.isInteger(days) || days < 1 || days > 3650)) {
    return jsonResponse(request, { error: "مدة غير صالحة." }, 400, M);
  }
  const defaultDays = planCode === "monthly" ? 30 : planCode === "yearly" ? 365 : null;
  const durationDays = planCode === "lifetime" ? null : (days ?? defaultDays);
  let expiresAt = null;
  if (p.expiresAt) {
    const t = Date.parse(p.expiresAt);
    if (!Number.isFinite(t) || t <= Date.now()) return jsonResponse(request, { error: "تاريخ انتهاء الكود غير صالح." }, 400, M);
    expiresAt = new Date(t).toISOString();
  }
  const note = String(p.note || "").slice(0, 160);
  const nowIso = new Date().toISOString();
  const codes = [];
  for (let i = 0; i < count; i += 1) {
    const { plain, normalized } = generateCode();
    await env.SITE_DB
      .prepare("INSERT INTO redeem_codes (code_hash, plan_code, duration_days, max_uses, expires_at, note, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")
      .bind(await hashCode(normalized), planCode, durationDays, maxUses, expiresAt, note, admin.uid, nowIso)
      .run();
    codes.push(plain);
  }
  return jsonResponse(request, { ok: true, planCode, durationDays, maxUses, expiresAt, codes }, 200, M);
}
