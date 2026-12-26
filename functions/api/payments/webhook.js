import { publicJsonResponse } from "../../_lib/admin.js";
import { resolvePaymentGatewayState } from "../../_lib/payments.js";
import { sha256Hex, verifyDodoWebhookSignature } from "../../_lib/dodo-payments.js";

const PAID_PLANS = ["monthly", "yearly", "lifetime"];
const DISPUTE_EVENTS = new Set([
  "dispute.opened", "dispute.challenged", "dispute.accepted",
  "dispute.expired", "dispute.cancelled", "dispute.won", "dispute.lost"
]);

function parseSummary(raw) {
  try {
    const value = JSON.parse(raw || "{}");
    return value && typeof value === "object" && !Array.isArray(value) ? value : {};
  } catch {
    return {};
  }
}

async function acknowledgeDuplicate(db, eventId, eventType, digest, nowIso) {
  await db.prepare(
    `INSERT OR IGNORE INTO payment_webhook_events
      (event_id, provider_code, event_type, payload_digest, status, received_at, processed_at)
     VALUES (?, 'dodo', ?, ?, 'processed', ?, ?)`
  ).bind(eventId, eventType, digest, nowIso, nowIso).run();
  await db.prepare(
    "UPDATE payment_webhook_events SET status = 'processed', processed_at = ? WHERE event_id = ? AND status = 'received'"
  ).bind(nowIso, eventId).run();
}

async function processPaymentSucceeded({ request, env, event, eventId, rawBody, nowIso }) {
  const payment = event.data;
  if (payment.is_update_payment_method === true) {
    return publicJsonResponse(request, { ok: true, received: true, ignored: true }, 200, "POST");
  }

  const metadata = payment.metadata && typeof payment.metadata === "object" ? payment.metadata : {};
  const sessionId = String(payment.checkout_session_id || "").trim();
  const paymentId = String(payment.payment_id || "").trim();
  const metadataTransactionId = String(metadata.sakina_transaction_id || "").trim();
  let transaction = null;

  if (sessionId) {
    transaction = await env.SITE_DB.prepare(
      "SELECT id, uid, plan_code, amount_cents, currency, status, raw_status_summary FROM payment_transactions WHERE provider_code = 'dodo' AND provider_session_id = ? LIMIT 1"
    ).bind(sessionId).first();
  }
  if (!transaction && metadataTransactionId) {
    transaction = await env.SITE_DB.prepare(
      "SELECT id, uid, plan_code, amount_cents, currency, status, raw_status_summary FROM payment_transactions WHERE provider_code = 'dodo' AND id = ? LIMIT 1"
    ).bind(metadataTransactionId).first();
  }

  const priorSummary = parseSummary(transaction?.raw_status_summary);
  if (transaction && paymentId && priorSummary.paymentId === paymentId && transaction.status !== "pending") {
    await acknowledgeDuplicate(env.SITE_DB, eventId, event.type, await sha256Hex(rawBody), nowIso);
    return publicJsonResponse(request, { ok: true, received: true, duplicatePayment: true }, 200, "POST");
  }

  const uid = String(transaction?.uid || metadata.sakina_uid || "").trim();
  const planCode = String(transaction?.plan_code || metadata.sakina_plan_code || "").trim().toLowerCase();
  if (!/^[A-Za-z0-9:_-]{1,128}$/.test(uid) || !PAID_PLANS.includes(planCode) || !paymentId) {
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

  const duration = planCode === "lifetime" ? null : Number(plan.duration_days || (planCode === "monthly" ? 30 : 365));
  if (planCode !== "lifetime" && (!Number.isInteger(duration) || duration < 1 || duration > 3650)) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_PLAN_DURATION" }, 409, "POST");
  }
  const expiresAt = duration == null ? null : new Date(Date.parse(nowIso) + duration * 86400000).toISOString();
  const summary = JSON.stringify({
    provider: "dodo", paymentId, subscriptionId: String(payment.subscription_id || "").slice(0, 180) || null,
    checkoutSessionId: sessionId || null, amountCents: amount, taxCents: tax, currency
  });
  const digest = await sha256Hex(rawBody);
  const renewalTxId = crypto.randomUUID();
  const auditId = crypto.randomUUID();
  const membershipNote = "Dodo payment " + paymentId;

  try {
    await env.SITE_DB.batch([
      env.SITE_DB.prepare(
        `INSERT OR IGNORE INTO payment_webhook_events
          (event_id, provider_code, event_type, payload_digest, status, received_at)
         VALUES (?, 'dodo', ?, ?, 'received', ?)`
      ).bind(eventId, event.type, digest, nowIso),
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
          AND NOT EXISTS (SELECT 1 FROM payment_transactions WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ?)`
      ).bind(renewalTxId, uid, eventId, planCode, amount, currency, summary, nowIso, nowIso, eventId, paymentId),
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
          AND EXISTS (SELECT 1 FROM payment_transactions WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ? AND status = 'verified')
          AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(auditId, planCode, expiresAt, summary, nowIso, uid, paymentId, eventId),
      env.SITE_DB.prepare(
        `UPDATE memberships
         SET plan_code = ?, status = 'active', source = 'payment_webhook',
             started_at = ?, expires_at = ?, revoked_at = NULL, revoked_reason = NULL,
             updated_at = ?, updated_by = 'dodo_webhook', note = ?
         WHERE uid = ?
           AND EXISTS (SELECT 1 FROM payment_transactions WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ? AND status = 'verified')
           AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(planCode, nowIso, expiresAt, nowIso, membershipNote, uid, paymentId, eventId),
      env.SITE_DB.prepare(
        `UPDATE payment_webhook_events SET status = 'processed', processed_at = ?
         WHERE event_id = ? AND status = 'received'
           AND EXISTS (SELECT 1 FROM payment_transactions WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ? AND status = 'verified')`
      ).bind(nowIso, eventId, paymentId)
    ]);
    return publicJsonResponse(request, { ok: true, received: true, processed: true }, 200, "POST");
  } catch (error) {
    console.error("Dodo payment webhook processing failed.", error);
    return publicJsonResponse(request, { ok: false, code: "WEBHOOK_PROCESSING_FAILED" }, 503, "POST");
  }
}

async function processLifecycleEvent({ request, env, event, eventId, rawBody, nowIso }) {
  const data = event.data;
  const paymentId = String(data.payment_id || "").trim();
  if (!paymentId) return publicJsonResponse(request, { ok: false, code: "MISSING_PAYMENT_REFERENCE" }, 400, "POST");

  const transaction = await env.SITE_DB.prepare(
    `SELECT id, uid, plan_code, status, raw_status_summary
     FROM payment_transactions
     WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ?
     ORDER BY verified_at DESC LIMIT 1`
  ).bind(paymentId).first();
  if (!transaction) {
    return publicJsonResponse(request, { ok: true, received: true, ignored: true, reason: "PAYMENT_NOT_LINKED" }, 200, "POST");
  }

  const previous = parseSummary(transaction.raw_status_summary);
  const eventTime = Date.parse(event.timestamp || "");
  const previousTime = Date.parse(previous.lifecycleTimestamp || "");
  if (Number.isFinite(eventTime) && Number.isFinite(previousTime) && eventTime < previousTime) {
    await acknowledgeDuplicate(env.SITE_DB, eventId, event.type, await sha256Hex(rawBody), nowIso);
    return publicJsonResponse(request, { ok: true, received: true, staleEvent: true }, 200, "POST");
  }

  const refundSucceeded = event.type === "refund.succeeded" && data.status === "succeeded";
  const fullRefund = refundSucceeded && data.is_partial === false;
  const disputeFinalLoss = ["dispute.accepted", "dispute.expired", "dispute.lost"].includes(event.type);
  const disputeOngoing = ["dispute.opened", "dispute.challenged"].includes(event.type);
  const disputeReversed = ["dispute.cancelled", "dispute.won"].includes(event.type);
  const nextSummary = {
    ...previous,
    ...(refundSucceeded ? {
      refundId: String(data.refund_id || "").slice(0, 180),
      refundAmount: Number.isInteger(Number(data.amount)) ? Number(data.amount) : null,
      refundCurrency: String(data.currency || "").toUpperCase() || null,
      fullRefund,
      refundStatus: "succeeded"
    } : {}),
    ...(DISPUTE_EVENTS.has(event.type) ? {
      disputeId: String(data.dispute_id || "").slice(0, 180),
      disputeStatus: event.type,
      disputeStage: String(data.dispute_stage || "").slice(0, 40)
    } : {}),
    lifecycleTimestamp: event.timestamp || nowIso
  };
  const nextStatus = fullRefund ? "refunded"
    : disputeFinalLoss ? "chargeback_lost"
    : disputeOngoing ? "disputed"
    : disputeReversed && ["disputed", "chargeback_lost"].includes(transaction.status) ? "verified"
    : transaction.status;
  const digest = await sha256Hex(rawBody);
  const auditId = crypto.randomUUID();
  const membershipReason = fullRefund ? "Full Dodo refund: " + paymentId : "Dodo dispute lost: " + paymentId;
  const shouldRevoke = fullRefund || disputeFinalLoss;
  const shouldRestore = disputeReversed && transaction.status === "chargeback_lost";

  try {
    const statements = [
      env.SITE_DB.prepare(
        `INSERT OR IGNORE INTO payment_webhook_events
          (event_id, provider_code, event_type, payload_digest, status, received_at)
         VALUES (?, 'dodo', ?, ?, 'received', ?)`
      ).bind(eventId, event.type, digest, nowIso),
      env.SITE_DB.prepare(
        `UPDATE payment_transactions SET status = ?, raw_status_summary = ?
         WHERE id = ? AND provider_code = 'dodo'
           AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
      ).bind(nextStatus, JSON.stringify(nextSummary), transaction.id, eventId)
    ];

    if (shouldRevoke) {
      statements.push(
        env.SITE_DB.prepare(
          `INSERT INTO membership_audit_logs (
            id, target_uid, actor_uid, actor_role, action,
            previous_plan, new_plan, previous_status, new_status,
            previous_expires_at, new_expires_at, reason, metadata_json, created_at
          )
          SELECT ?, uid, 'dodo_webhook', 'webhook', 'revoke',
            plan_code, plan_code, status, 'revoked', expires_at, expires_at,
            ?, ?, ?
          FROM memberships
          WHERE uid = ? AND note = ?
            AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
        ).bind(auditId, membershipReason, JSON.stringify({ provider: "dodo", paymentId, eventType: event.type }), nowIso, transaction.uid, "Dodo payment " + paymentId, eventId),
        env.SITE_DB.prepare(
          `UPDATE memberships
           SET status = 'revoked', revoked_at = ?, revoked_reason = ?,
               updated_at = ?, updated_by = 'dodo_webhook'
           WHERE uid = ? AND note = ?
             AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
        ).bind(nowIso, membershipReason, nowIso, transaction.uid, "Dodo payment " + paymentId, eventId)
      );
    }

    if (shouldRestore) {
      statements.push(
        env.SITE_DB.prepare(
          `INSERT INTO membership_audit_logs (
            id, target_uid, actor_uid, actor_role, action,
            previous_plan, new_plan, previous_status, new_status,
            previous_expires_at, new_expires_at, reason, metadata_json, created_at
          )
          SELECT ?, uid, 'dodo_webhook', 'webhook', 'restore',
            plan_code, plan_code, status, 'active', expires_at, expires_at,
            'Dodo dispute resolved in merchant favor', ?, ?
          FROM memberships
          WHERE uid = ? AND note = ? AND revoked_reason = ?
            AND (plan_code = 'lifetime' OR (expires_at IS NOT NULL AND expires_at > ?))
            AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
        ).bind(crypto.randomUUID(), JSON.stringify({ provider: "dodo", paymentId, eventType: event.type }), nowIso, transaction.uid, "Dodo payment " + paymentId, "Dodo dispute lost: " + paymentId, nowIso, eventId),
        env.SITE_DB.prepare(
          `UPDATE memberships
           SET status = 'active', revoked_at = NULL, revoked_reason = NULL,
               updated_at = ?, updated_by = 'dodo_webhook'
           WHERE uid = ? AND note = ? AND revoked_reason = ?
             AND (plan_code = 'lifetime' OR (expires_at IS NOT NULL AND expires_at > ?))
             AND EXISTS (SELECT 1 FROM payment_webhook_events WHERE event_id = ? AND status = 'received')`
        ).bind(nowIso, transaction.uid, "Dodo payment " + paymentId, "Dodo dispute lost: " + paymentId, nowIso, eventId)
      );
    }

    statements.push(
      env.SITE_DB.prepare(
        "UPDATE payment_webhook_events SET status = 'processed', processed_at = ? WHERE event_id = ? AND status = 'received'"
      ).bind(nowIso, eventId)
    );
    await env.SITE_DB.batch(statements);
    return publicJsonResponse(request, { ok: true, received: true, processed: true }, 200, "POST");
  } catch (error) {
    console.error("Dodo lifecycle webhook processing failed.", error);
    return publicJsonResponse(request, { ok: false, code: "WEBHOOK_PROCESSING_FAILED" }, 503, "POST");
  }
}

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
  if (!eventId || eventId.length > 200 || !eventType || !event?.data || typeof event.data !== "object") {
    return publicJsonResponse(request, { ok: false, code: "INVALID_WEBHOOK_EVENT" }, 400, "POST");
  }

  const nowIso = new Date().toISOString();
  if (eventType === "payment.succeeded") {
    return processPaymentSucceeded({ request, env, event, eventId, rawBody, nowIso });
  }
  if (eventType === "refund.succeeded" || DISPUTE_EVENTS.has(eventType)) {
    return processLifecycleEvent({ request, env, event, eventId, rawBody, nowIso });
  }

  return publicJsonResponse(request, { ok: true, received: true, ignored: true }, 200, "POST");
}
