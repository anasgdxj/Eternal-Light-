import { publicJsonResponse } from "../../_lib/admin.js";
import { resolvePaymentGatewayState, verifyHmacSha256Signature } from "../../_lib/payments.js";

/**
 * Provider-agnostic payment webhook endpoint.
 * Remains strictly DISABLED (HTTP 503) until an international payment gateway is
 * officially activated with PAYMENT_GATEWAY_ENABLED="true" and PAYMENT_WEBHOOK_SECRET.
 */
export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { ok: false, error: "Database unavailable." }, 503, "POST");
  }

  const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);
  if (!gateway.enabled) {
    return publicJsonResponse(
      request,
      {
        ok: false,
        code: "PAYMENT_DISABLED",
        error: "Payment webhooks are disabled until official gateway activation."
      },
      503,
      "POST"
    );
  }

  const secret = env?.PAYMENT_WEBHOOK_SECRET || "";
  const signature = request.headers.get("X-Payment-Signature") || "";
  const rawBody = await request.text();
  const validSig = await verifyHmacSha256Signature(rawBody, signature, secret);
  if (!validSig) {
    return publicJsonResponse(
      request,
      { ok: false, code: "INVALID_WEBHOOK_SIGNATURE", error: "Unauthorized webhook signature." },
      401,
      "POST"
    );
  }

  // Future provider verification handler will:
  // 1) Parse verified provider event ID + provider_session_id (idempotent insert).
  // 2) Verify amount_cents and currency match membership_plans exactly.
  // 3) Upgrade memberships table inside server logic + write payment_webhook audit log.
  return publicJsonResponse(
    request,
    { ok: false, code: "WEBHOOK_ADAPTER_NOT_CONFIGURED", error: "Provider webhook parser pending." },
    501,
    "POST"
  );
}
