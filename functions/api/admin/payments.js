import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";
import { grantMembership } from "../../_lib/fulfillment.js";

const M = "GET, POST, OPTIONS";

export function onRequestOptions({ request }) {
  return optionsResponse(request, M);
}

export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل." }, admin.status, M);
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة البيانات غير متاحة." }, 503, M);
  const rows = await env.SITE_DB
    .prepare(`SELECT t.id, t.uid, u.email, t.provider_code, t.plan_code, t.amount_cents, t.currency, t.status, t.raw_status_summary, t.created_at, t.verified_at
              FROM payment_transactions t LEFT JOIN app_users u ON u.uid = t.uid
              WHERE t.provider_code = 'manual_transfer' ORDER BY t.created_at DESC LIMIT 200`)
    .all();
  return jsonResponse(request, { requests: rows.results || [] }, 200, M);
}

/** Approve (grants the plan after the admin confirmed the money arrived) or reject a manual transfer. */
export async function onRequestPost({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل." }, admin.status, M);
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة البيانات غير متاحة." }, 503, M);
  let p = {};
  try { p = await request.json(); } catch (_) {}
  const id = String(p.requestId || "");
  const decision = String(p.decision || "");
  if (!["approve", "reject"].includes(decision)) return jsonResponse(request, { error: "قرار غير صالح." }, 400, M);

  const tx = await env.SITE_DB.prepare("SELECT * FROM payment_transactions WHERE id = ? AND provider_code = 'manual_transfer'").bind(id).first();
  if (!tx) return jsonResponse(request, { error: "الطلب غير موجود." }, 404, M);
  if (tx.status !== "pending") return jsonResponse(request, { error: "تمت معالجة هذا الطلب مسبقاً." }, 409, M);

  const nowIso = new Date().toISOString();
  // Claim the request first so a double click cannot grant twice.
  const claim = await env.SITE_DB
    .prepare("UPDATE payment_transactions SET status = ?, verified_at = ? WHERE id = ? AND status = 'pending'")
    .bind(decision === "approve" ? "verified" : "canceled", nowIso, id)
    .run();
  if (!claim?.meta?.changes) return jsonResponse(request, { error: "تمت معالجة هذا الطلب مسبقاً." }, 409, M);

  if (decision === "approve") {
    const granted = await grantMembership(env.SITE_DB, { uid: tx.uid, planCode: tx.plan_code, source: "admin_manual", channel: `manual:${admin.uid}`, reference: id }, new Date());
    if (!granted.ok) return jsonResponse(request, { error: "تعذر منح العضوية." }, 500, M);
  }
  return jsonResponse(request, { ok: true, status: decision === "approve" ? "verified" : "canceled" }, 200, M);
}
