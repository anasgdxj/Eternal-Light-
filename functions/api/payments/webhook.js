import { publicJsonResponse } from "../../_lib/admin.js";
import { resolvePaymentGatewayState } from "../../_lib/payments.js";
import { sha256Hex, verifyDodoWebhookSignature } from "../../_lib/dodo-payments.js";

export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { ok: false, error: "Database unavailable." }, 503, "POST");
  const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);
  if (!gateway.enabled || gateway.providerCode !== "dodo") {
    return publicJsonResponse(request, { ok: false, code: "PAYMENT_DISABLED", error: "Dodo Payments webhooks are disabled until merchant activation." }, 503, "POST");
  }

  const rawBody = await request.text();
  if (new TextEncoder().encode(rawBody).byteLength > 64000) return publicJsonResponse(request, { ok: false, code: "WEBHOOK_TOO_LARGE" }, 413, "POST");
  const valid = await verifyDodoWebhookSignature(rawBody, request.headers, env.DODO_PAYMENTS_WEBHOOK_KEY);
  if (!valid) return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_SIGNATURE" }, 401, "POST");

  let event;
  try { event = JSON.parse(rawBody); } catch { return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_BODY" }, 400, "POST"); }
  const eventId = String(request.headers.get("webhook-id") || "").trim();
  const eventType = String(event?.type || "");
  if (!eventId || !eventType || !event?.data || typeof event.data !== "object") {
    return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_EVENT" }, 400, "POST");
  }
  if (eventType !== "payment.succeeded" || event.data.is_update_payment_method === true) {
    return publicJsonResponse(request, { ok: true, received: true, ignored: true }, 200, "POST");
  }

  const payment = event.data;
  const metadata = payment.metadata && typeof payment.metadata === "object" ? payment.metadata : {};
  const sessionId = String(payment.checkout_session_id || "").trim();
  const metadataTransactionId = String(metadata.sakina_transaction_id || "").trim();
  let transaction = null;

  if (sessionId) {
    transaction = await env.SITE_DB.prepare(
      "SELECT id, uid, plan_code, amount_cents, currency, status FROM payment_transactions WHERE provider_code = 'dodo' AND provider_session_id = ? LIMIT 1"
    ).bind(sessionId).first();
  }
  if (!transaction && metadataTransactionId) {
    transaction = await env.SITE_DB.prepare(
      "SELECT id, uid, plan_code, amount_cents, currency, status FROM payment_transactions WHERE provider_code = 'dodo' AND id = ? LIMIT 1"
    ).bind(metadataTransactionId).first();
  }

  const uid = String(transaction?.uid || metadata.sakina_uid || "").trim();
  const planCode = String(transaction?.plan_code || metadata.sakina_plan_code || "").trim().toLowerCase();
  if (!/^[A-Za-z0-9:_-]{1,128}$/.test(uid) || !["monthly", "yearly", "lifetime"].includes(planCode)) {
    return publicJsonResponse(request, { ok: false, code: "UNMATCHED_PAYMENT" }, 400, "POST");
  }
  if (transaction && (
    String(metadata.sakina_uid || uid) !== uid ||
    String(metadata.sakina_plan_code || planCode).toLowerCase() !== planCode
  )) return publicJsonResponse(request, { ok: false, code: "PAYMENT_METADATA_MISMATCH" }, 400, "POST");

  const plan = await env.SITE_DB.prepare(
    "SELECT code, price_cents, currency, duration_days, is_active FROM membership_plans WHERE code = ? LIMIT 1"
  ).bind(planCode).first();
  if (!plan || Number(plan.is_active) !== 1) return publicJsonResponse(request, { ok: false, code: "PLAN_UNAVAILABLE" }, 409, "POST");

  const total = Number(payment.total_amount);
  const tax = Number(payment.tax || 0);
  const amount = total - tax;
  const currency = String(payment.currency || "").toUpperCase();
  const expectedAmount = transaction ? Number(transaction.amount_cents) : Number(plan.price_cents);
  const expectedCurrency = String(transaction?.currency || plan.currency || "").toUpperCase();
  if (!Number.isInteger(total) || !Number.isInteger(tax) || tax < 0 ||
      !Number.isInteger(amount) || amount !== expectedAmount || currency !== expectedCurrency) {
    return publicJsonResponse(request, { ok: false, code: "PAYMENT_AMOUNT_MISMATCH" }, 409, "POST");
  }

  const now = new Date();
  const nowIso = now.toISOString();
  const duration = planCode === "lifetime" ? null : Number(plan.duration_days || (planCode === "monthly" ? 30 : 365));
  if (planCode !== "lifetime" && (!Number.isInteger(duration) || duration < 1 || duration > 3650)) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_PLAN_DURATION" }, 409, "POST");
  }
  const expiresAt = duration == null ? null : new Date(now.getTime() + duration * 86400000).toISOString();
  const summary = JSON.stringify({
    provider: "dodo", paymentId: String(payment.payment_id || "").slice(0, 180),
    subscriptionId: String(payment.subscription_id || "").slice(0, 180) || null,
    checkoutSessionId: sessionId || null, amountCents: amount, taxCents: tax, currency
  });
  const digest = await sha256Hex(rawBody);
  const renewalTxId = crypto.randomUUID();
  const auditId = crypto.randomUUID();

  try {
    await env.SITE_DB.batch([
      env.SITE_DB.prepare(
        `INSERT OR IGNORE INTO payment_webhook_events
          (event_id, provider_code, event_type, payload_digest, status, received_at)
         VALUES (?, 'dodo', ?, ?, 'received', ?)`
      ).bind(eventId, eventType, digest, nowIso),

      env.SITE_DB.prepare(
        `UPDATE payment_transactions
         SET status = 'verified', webhook_event_id = ?, amount_cents = ?, currency = ?,
             raw_status_summary = ?, verified_at = ?
         WHERE id = ? AND provider_code = 'dodo' AND status = 'pending'
           AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(eventId, amount, currency, summary, nowIso, transaction?.id || "", eventId),

      env.SITE_DB.prepare(
        `INSERT INTO payment_transactions (
          id, uid, provider_code, provider_session_id, webhook_event_id, plan_code,
          amount_cents, currency, status, raw_status_summary, created_at, verified_at
        )
        SELECT ?, ?, 'dodo', NULL, ?, ?, ?, ?, 'verified', ?, ?, ?
        WHERE EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')
          AND NOT EXISTS (SELECT 1 FROM payment_transactions WHERE webhook_event_id = ?)`
      ).bind(renewalTxId, uid, eventId, planCode, amount, currency, summary, nowIso, nowIso, eventId, eventId),

      env.SITE_DB.prepare(
        `INSERT INTO membership_audit_logs (
          id, target_uid, actor_uid, actor_role, action,
          previous_plan, new_plan, previous_status, new_status,
          previous_expires_at, new_expires_at, reason, metadata_json, created_at
        )
        SELECT ?, uid, 'dodo_webhook', 'webhook', 'grant',
          plan_code, ?, status, 'active', expires_at, ?,
          'Verified Dodo Payments payment', ?, ?
        FROM memberships
        WHERE uid = ?
          AND EXISTS (SELECT 1 FROM payment_transactions WHERE webhook_event_id = ? AND status = 'verified')
          AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(auditId, planCode, expiresAt, summary, nowIso, uid, eventId, eventId),

      env.SITE_DB.prepare(
        `UPDATE memberships
         SET plan_code = ?, status = 'active', source = 'payment_webhook',
             started_at = ?, expires_at = ?, revoked_at = NULL, revoked_reason = NULL,
             updated_at = ?, updated_by = 'dodo_webhook', note = 'Verified Dodo Payments payment'
         WHERE uid = ?
           AND EXISTS (SELECT 1 FROM payment_transactions WHERE webhook_event_id = ? AND status = 'verified')
           AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(planCode, nowIso, expiresAt, nowIso, uid, eventId, eventId),

      env.SITE_DB.prepare(
        `UPDATE payment_webhook_events SET status = 'processed', processed_at = ?
         WHERE event_id = ? AND status = 'received'
           AND EXISTS (SELECT 1 FROM payment_transactions WHERE webhook_event_id = ? AND status = 'verified')`
      ).bind(nowIso, eventId, eventId)
    ]);
    return publicJsonResponse(request, { ok: true, received: true, processed: true }, 200, "POST");
  } catch (error) {
    console.error("Dodo payment webhook processing failed.", error);
    return publicJsonResponse(request, { ok: false, code: "WEBHOOK_PROCESSING_FAILED" }, 503, "POST");
  }
}
