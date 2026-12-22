import { publicJsonResponse, publicOptionsResponse, verifyFirebaseUser } from "../../_lib/admin.js";
import { PAID_PLANS, syncAndReadMembership } from "../../_lib/membership.js";
import { recordBlockedCheckoutAttempt, resolvePaymentGatewayState } from "../../_lib/payments.js";
import { createStripeCheckoutSession, stripeConfigured } from "../../_lib/providers/stripe.js";

const M = "POST, OPTIONS";
const RETURN_BASE = "https://noor-alabad.pages.dev/plus/";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, M);
}

export async function onRequestPost({ request, env, fetchImpl }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "خدمة الدفع غير متاحة." }, 503, M);

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, M);

  let payload = {};
  try { payload = await request.json(); } catch (_) { payload = {}; }

  // PCI boundary: raw card fields are never accepted.
  if (payload && (payload.cardNumber || payload.cvv || payload.pan || payload.expiryMonth)) {
    return publicJsonResponse(request, { ok: false, code: "CARD_DATA_PROHIBITED", error: "يُمنع إرسال بيانات البطاقة المصرفية إلى خوادم التطبيق." }, 400, M);
  }

  try {
    await syncAndReadMembership(env.SITE_DB, auth, new Date());
    const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);
    const planCode = String(payload?.planCode || "");

    if (!gateway.enabled && !(env.PAYMENT_GATEWAY_ENABLED === "true" && stripeConfigured(env))) {
      await recordBlockedCheckoutAttempt(env.SITE_DB, auth.uid, planCode, gateway.providerCode);
      return publicJsonResponse(request, { ok: false, code: "PAYMENT_DISABLED", paymentEnabled: false, mode: "disabled", error: gateway.noticeAr, messageEn: gateway.noticeEn }, 503, M);
    }
    if (!PAID_PLANS.includes(planCode)) {
      return publicJsonResponse(request, { ok: false, code: "INVALID_PLAN", error: "خطة غير صالحة." }, 400, M);
    }
    if (!stripeConfigured(env)) {
      return publicJsonResponse(request, { ok: false, code: "PROVIDER_ADAPTER_PENDING", paymentEnabled: false, error: "بوابة الدفع المحددة لم يُستكمل ربطها التشغيلي بعد." }, 503, M);
    }

    const planRow = await env.SITE_DB.prepare("SELECT * FROM membership_plans WHERE code = ? AND is_active = 1").bind(planCode).first();
    if (!planRow || Number(planRow.price_cents) <= 0) {
      return publicJsonResponse(request, { ok: false, code: "PLAN_UNAVAILABLE", error: "الخطة غير متاحة." }, 404, M);
    }
    const plan = {
      code: planRow.code,
      nameEn: planRow.name_en,
      billingCycle: planRow.billing_cycle,
      priceCents: Number(planRow.price_cents),
      currency: String(planRow.currency || "USD")
    };

    // Return URLs are fixed server-side; the client can never redirect a paid session elsewhere.
    const session = await createStripeCheckoutSession(env, {
      plan,
      uid: auth.uid,
      email: auth.email,
      successUrl: `${RETURN_BASE}?checkout=success`,
      cancelUrl: `${RETURN_BASE}?checkout=cancelled`,
      fetchImpl: fetchImpl || fetch
    });

    await env.SITE_DB
      .prepare(`INSERT INTO payment_transactions (id, uid, provider_code, provider_session_id, plan_code, amount_cents, currency, status, raw_status_summary, created_at)
                VALUES (?, ?, 'stripe', ?, ?, ?, ?, 'pending', 'Hosted checkout session created', ?)`)
      .bind(crypto.randomUUID(), auth.uid, session.sessionId, plan.code, plan.priceCents, plan.currency.toUpperCase(), new Date().toISOString())
      .run();

    return publicJsonResponse(request, { ok: true, checkoutUrl: session.url, sessionId: session.sessionId, provider: "stripe" }, 200, M);
  } catch (error) {
    console.error("Checkout failed.", error);
    return publicJsonResponse(request, { error: "تعذر معالجة طلب الدفع." }, 503, M);
  }
}
