import { publicJsonResponse, publicOptionsResponse, verifyFirebaseUser } from "../../_lib/admin.js";
import { PAID_PLANS, syncAndReadMembership } from "../../_lib/membership.js";
import { buildPaymentMethods } from "../../_lib/paymentMethods.js";

const M = "POST, OPTIONS";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, M);
}

/** Records a manual-transfer claim (reference + note). An admin verifies the money and approves it. */
export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "الخدمة غير متاحة." }, 503, M);
  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, M);

  let payload = {};
  try { payload = await request.json(); } catch (_) {}
  const manual = buildPaymentMethods(env).find(m => m.id === "manual_transfer");
  const optionId = String(payload?.optionId || "");
  if (!manual?.enabled || !manual.options.some(o => o.id === optionId)) {
    return publicJsonResponse(request, { ok: false, code: "MANUAL_DISABLED", error: "طريقة التحويل غير متاحة." }, 503, M);
  }
  const planCode = String(payload?.planCode || "");
  const reference = String(payload?.reference || "").trim().slice(0, 120);
  const note = String(payload?.note || "").trim().slice(0, 240);
  if (!PAID_PLANS.includes(planCode) || reference.length < 4) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_REQUEST", error: "أدخل رقم/مرجع التحويل (٤ أحرف على الأقل) واختر الخطة." }, 400, M);
  }

  const db = env.SITE_DB;
  const now = new Date();
  try {
    await syncAndReadMembership(db, auth, now);
    const pending = await db.prepare("SELECT COUNT(*) AS n FROM payment_transactions WHERE uid = ? AND provider_code = 'manual_transfer' AND status = 'pending'").bind(auth.uid).first();
    if (Number(pending?.n || 0) >= 3) {
      return publicJsonResponse(request, { ok: false, code: "TOO_MANY_PENDING", error: "لديك طلبات قيد المراجعة بالفعل." }, 429, M);
    }
    const plan = await db.prepare("SELECT price_cents, currency FROM membership_plans WHERE code = ? AND is_active = 1").bind(planCode).first();
    if (!plan) return publicJsonResponse(request, { ok: false, code: "PLAN_UNAVAILABLE", error: "الخطة غير متاحة." }, 404, M);
    const id = crypto.randomUUID();
    await db
      .prepare(`INSERT INTO payment_transactions (id, uid, provider_code, provider_session_id, plan_code, amount_cents, currency, status, raw_status_summary, created_at)
                VALUES (?, ?, 'manual_transfer', ?, ?, ?, ?, 'pending', ?, ?)`)
      .bind(id, auth.uid, `${optionId}:${id}`, planCode, Number(plan.price_cents), String(plan.currency).toUpperCase(), `${optionId} | ref: ${reference} | ${note}`.slice(0, 400), now.toISOString())
      .run();
    return publicJsonResponse(request, { ok: true, requestId: id, status: "pending" }, 200, M);
  } catch (error) {
    console.error("Manual request failed.", error);
    return publicJsonResponse(request, { error: "تعذر تسجيل الطلب." }, 503, M);
  }
}
