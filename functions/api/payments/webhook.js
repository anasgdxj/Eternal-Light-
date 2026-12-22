import { publicJsonResponse } from "../../_lib/admin.js";
import { resolvePaymentGatewayState, verifyHmacSha256Signature } from "../../_lib/payments.js";
import { stripeConfigured, verifyStripeSignature } from "../../_lib/providers/stripe.js";
import { grantMembership } from "../../_lib/fulfillment.js";
import { PAID_PLANS } from "../../_lib/membership.js";

/**
 * Payment webhook. Stripe events are verified with the Stripe-Signature header; the legacy
 * generic HMAC path stays disabled until a provider adapter is configured.
 */
export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { ok: false, error: "Database unavailable." }, 503, "POST");

  const stripeSig = request.headers.get("Stripe-Signature");
  if (stripeSig) return handleStripe({ request, env, stripeSig });

  const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);
  if (!gateway.enabled) {
    return publicJsonResponse(request, { ok: false, code: "PAYMENT_DISABLED", error: "Payment webhooks are disabled until official gateway activation." }, 503, "POST");
  }
  const secret = env?.PAYMENT_WEBHOOK_SECRET || "";
  const signature = request.headers.get("X-Payment-Signature") || "";
  const rawBody = await request.text();
  const validSig = await verifyHmacSha256Signature(rawBody, signature, secret);
  if (!validSig) return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_SIGNATURE", error: "Unauthorized webhook signature." }, 401, "POST");
  return publicJsonResponse(request, { ok: false, code: "WEBHOOK_ADAPTER_NOT_CONFIGURED", error: "Provider webhook parser pending." }, 501, "POST");
}

async function handleStripe({ request, env, stripeSig }) {
  if (env.PAYMENT_GATEWAY_ENABLED !== "true" || !stripeConfigured(env) || !env.STRIPE_WEBHOOK_SECRET) {
    return publicJsonResponse(request, { ok: false, code: "PAYMENT_DISABLED", error: "Stripe webhooks are not enabled." }, 503, "POST");
  }
  const rawBody = await request.text();
  if (!(await verifyStripeSignature(rawBody, stripeSig, env.STRIPE_WEBHOOK_SECRET))) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_SIGNATURE", error: "Unauthorized webhook signature." }, 401, "POST");
  }

  let event;
  try { event = JSON.parse(rawBody); } catch (_) { return publicJsonResponse(request, { ok: false, error: "Bad payload." }, 400, "POST"); }
  const obj = event?.data?.object || {};
  const db = env.SITE_DB;
  const now = new Date();
  const nowIso = now.toISOString();

  // Subscriptions are fulfilled on invoice.paid (first payment + renewals); one-time purchases on checkout completion.
  let uid = null, planCode = null, paidAmount = null, currency = null, reference = null, relevant = false;
  if (event.type === "checkout.session.completed" && obj.mode === "payment" && obj.payment_status === "paid") {
    relevant = true;
    uid = obj.metadata?.uid || obj.client_reference_id;
    planCode = obj.metadata?.plan_code;
    paidAmount = obj.amount_total;
    currency = obj.currency;
    reference = obj.id;
  } else if (event.type === "invoice.paid") {
    relevant = true;
    const md = obj.parent?.subscription_details?.metadata || obj.subscription_details?.metadata || obj.lines?.data?.[0]?.metadata || {};
    uid = md.uid;
    planCode = md.plan_code;
    paidAmount = obj.amount_paid;
    currency = obj.currency;
    reference = obj.id;
  }
  if (!relevant) return publicJsonResponse(request, { ok: true, ignored: true }, 200, "POST");

  if (!uid || !/^[A-Za-z0-9:_-]{1,128}$/.test(uid) || !PAID_PLANS.includes(planCode)) {
    return publicJsonResponse(request, { ok: true, ignored: true, reason: "missing_metadata" }, 200, "POST");
  }

  const plan = await db.prepare("SELECT code, price_cents, currency FROM membership_plans WHERE code = ?").bind(planCode).first();
  const user = await db.prepare("SELECT uid FROM app_users WHERE uid = ?").bind(uid).first();
  const amountOk = plan && Number(plan.price_cents) === Number(paidAmount) && String(plan.currency).toLowerCase() === String(currency || "").toLowerCase();
  const status = user && amountOk ? "verified" : "failed";

  // Idempotency: the unique (provider_code, webhook_event_id) index rejects replays.
  try {
    await db
      .prepare(`INSERT INTO payment_transactions (id, uid, provider_code, provider_session_id, webhook_event_id, plan_code, amount_cents, currency, status, raw_status_summary, created_at, verified_at)
                VALUES (?, ?, 'stripe', NULL, ?, ?, ?, ?, ?, ?, ?, ?)`)
      .bind(crypto.randomUUID(), uid, event.id, planCode, Number(paidAmount) || 0, String(currency || "usd").toUpperCase().slice(0, 3), status, `${event.type} ${reference}`.slice(0, 200), nowIso, status === "verified" ? nowIso : null)
      .run();
  } catch (_) {
    return publicJsonResponse(request, { ok: true, duplicate: true }, 200, "POST");
  }
  if (status !== "verified") {
    return publicJsonResponse(request, { ok: false, code: "VERIFICATION_FAILED" }, 200, "POST");
  }
  await grantMembership(db, { uid, planCode, source: "payment_webhook", channel: "stripe", reference }, now);
  return publicJsonResponse(request, { ok: true }, 200, "POST");
}
