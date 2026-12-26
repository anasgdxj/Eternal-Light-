import { publicJsonResponse, publicOptionsResponse, verifyFirebaseUser } from "../../_lib/admin.js";
import { PAID_PLANS, syncAndReadMembership } from "../../_lib/membership.js";
import { createDodoCheckoutSession } from "../../_lib/dodo-payments.js";
import { recordBlockedCheckoutAttempt, resolvePaymentGatewayState } from "../../_lib/payments.js";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "POST, OPTIONS");
}

export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "خدمة الدفع غير متاحة." }, 503, "POST, OPTIONS");
  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, "POST, OPTIONS");

  let payload;
  try { payload = await request.json(); } catch { return publicJsonResponse(request, { error: "صيغة الطلب غير صحيحة." }, 400, "POST, OPTIONS"); }
  if (!payload || typeof payload !== "object" || Array.isArray(payload)) {
    return publicJsonResponse(request, { error: "بيانات الطلب غير صالحة." }, 400, "POST, OPTIONS");
  }
  if (payload.cardNumber || payload.cvv || payload.pan || payload.expiryMonth) {
    return publicJsonResponse(request, { ok: false, code: "CARD_DATA_PROHIBITED", error: "يُمنع إرسال بيانات البطاقة المصرفية إلى خوادم التطبيق." }, 400, "POST, OPTIONS");
  }
  const planCode = String(payload.planCode || "").trim().toLowerCase();
  if (!PAID_PLANS.includes(planCode)) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_PLAN", error: "اختر باقة مدفوعة صالحة." }, 400, "POST, OPTIONS");
  }

  try {
    await syncAndReadMembership(env.SITE_DB, auth, new Date());
    const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);
    if (!gateway.enabled) {
      await recordBlockedCheckoutAttempt(env.SITE_DB, auth.uid, planCode, gateway.providerCode);
      return publicJsonResponse(request, {
        ok: false, code: "PAYMENT_DISABLED", paymentEnabled: false, mode: "disabled",
        error: gateway.noticeAr, messageEn: gateway.noticeEn
      }, 503, "POST, OPTIONS");
    }
    if (gateway.providerCode !== "dodo") {
      return publicJsonResponse(request, { ok: false, code: "PROVIDER_ADAPTER_PENDING", paymentEnabled: false }, 503, "POST, OPTIONS");
    }

    const plan = await env.SITE_DB.prepare(
      "SELECT code, price_cents, currency, is_active FROM membership_plans WHERE code = ? LIMIT 1"
    ).bind(planCode).first();
    if (!plan || Number(plan.is_active) !== 1 || Number(plan.price_cents) <= 0) {
      return publicJsonResponse(request, { ok: false, code: "PLAN_UNAVAILABLE", error: "هذه الباقة غير متاحة للشراء حالياً." }, 409, "POST, OPTIONS");
    }
    const currency = String(plan.currency || "").toUpperCase();
    if (!gateway.supportedCurrencies.includes(currency) || !["USD", "EUR", "TRY"].includes(currency)) {
      return publicJsonResponse(request, { ok: false, code: "UNSUPPORTED_CURRENCY", error: "عملة هذه الباقة غير مدعومة حالياً." }, 409, "POST, OPTIONS");
    }

    const transactionId = crypto.randomUUID();
    const checkout = await createDodoCheckoutSession({
      env, mode: gateway.mode, planCode, transactionId, uid: auth.uid,
      email: auth.email, displayName: auth.displayName
    });
    await env.SITE_DB.prepare(
      `INSERT INTO payment_transactions (
        id, uid, provider_code, provider_session_id, plan_code, amount_cents,
        currency, status, raw_status_summary, created_at
      ) VALUES (?, ?, 'dodo', ?, ?, ?, ?, 'pending', ?, ?)`
    ).bind(
      transactionId, auth.uid, checkout.sessionId, planCode, Number(plan.price_cents),
      currency, JSON.stringify({ provider: "dodo", mode: gateway.mode }), new Date().toISOString()
    ).run();

    return publicJsonResponse(request, { ok: true, provider: "dodo", sessionId: checkout.sessionId, checkoutUrl: checkout.checkoutUrl }, 201, "POST, OPTIONS");
  } catch (error) {
    console.error("Dodo checkout session creation failed.", error);
    return publicJsonResponse(request, { ok: false, code: "CHECKOUT_FAILED", error: "تعذر إنشاء جلسة الدفع. حاول مرة أخرى لاحقاً." }, 502, "POST, OPTIONS");
  }
}
