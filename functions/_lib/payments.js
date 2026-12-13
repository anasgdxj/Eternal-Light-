import { PAID_PLANS, writeAuditLog } from "./membership.js";

/**
 * Payment gateway readiness layer (provider-agnostic).
 * Strictly DISABLED by default while individual international payment gateway approval is pending.
 * Never collects, transmits, or stores raw card numbers (PAN/CVV).
 */
export async function resolvePaymentGatewayState(env, db) {
  const envEnabled = env?.PAYMENT_GATEWAY_ENABLED === "true";
  let defaultProvider = {
    code: "international_gateway",
    display_name: "International Payment Gateway (Pending Official Activation)",
    mode: "disabled",
    supported_currencies: ["USD", "EUR", "TRY"]
  };

  if (db) {
    try {
      const row = await db
        .prepare("SELECT code, display_name, mode, supported_currencies FROM payment_providers WHERE is_default = 1 LIMIT 1")
        .first();
      if (row) {
        let currencies = ["USD", "EUR", "TRY"];
        try {
          const parsed = JSON.parse(row.supported_currencies || "[]");
          if (Array.isArray(parsed) && parsed.length) currencies = parsed;
        } catch (_) {}
        defaultProvider = {
          code: row.code,
          display_name: row.display_name,
          mode: row.mode,
          supported_currencies: currencies
        };
      }
    } catch (_) {
      // Migration 0002 may not be applied yet; keep safe disabled default.
    }
  }

  const isLiveOrSandbox = envEnabled && (defaultProvider.mode === "live" || defaultProvider.mode === "sandbox");
  return {
    enabled: isLiveOrSandbox,
    mode: isLiveOrSandbox ? defaultProvider.mode : "disabled",
    providerCode: defaultProvider.code,
    providerDisplayName: defaultProvider.display_name,
    supportedCurrencies: defaultProvider.supported_currencies,
    noticeAr: "الدفع الإلكتروني معطّل حالياً حتى استكمال التفعيل الرسمي لبوابة الدفع الدولية. لن يتم تحصيل أي مبالغ.",
    noticeEn: "Online payments are currently disabled pending official international gateway activation. No charges will be made."
  };
}

export async function recordBlockedCheckoutAttempt(db, uid, planCode, providerCode, nowIso = new Date().toISOString()) {
  if (!db || !uid) return;
  const safePlan = PAID_PLANS.includes(planCode) ? planCode : "monthly";
  const txId = crypto.randomUUID();
  await db
    .prepare(
      `INSERT INTO payment_transactions (
        id, uid, provider_code, plan_code, amount_cents, currency, status, raw_status_summary, created_at
      ) VALUES (?, ?, ?, ?, 0, 'USD', 'disabled_rejected', 'Checkout blocked: payment gateway is disabled', ?)`
    )
    .bind(txId, uid, providerCode || "international_gateway", safePlan, nowIso)
    .run();

  await writeAuditLog(db, {
    targetUid: uid,
    actorUid: uid,
    actorRole: "user",
    action: "payment_blocked",
    newPlan: safePlan,
    newStatus: "disabled_rejected",
    reason: "Checkout attempted while payment gateway is disabled",
    metadata: { providerCode: providerCode || "international_gateway" },
    createdAt: nowIso
  });
}

/**
 * Constant-time HMAC-SHA256 verification helper for future international payment webhooks.
 */
export async function verifyHmacSha256Signature(rawBody, signatureHex, secret) {
  if (!secret || !signatureHex || typeof rawBody !== "string") return false;
  const normalizedSig = String(signatureHex).trim().toLowerCase().replace(/^sha256=/, "");
  if (!/^[0-9a-f]{64}$/.test(normalizedSig)) return false;

  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sigBuf = await crypto.subtle.sign("HMAC", key, enc.encode(rawBody));
  const expectedHex = Array.from(new Uint8Array(sigBuf))
    .map(b => b.toString(16).padStart(2, "0"))
    .join("");

  let diff = 0;
  for (let i = 0; i < expectedHex.length; i += 1) {
    diff |= expectedHex.charCodeAt(i) ^ normalizedSig.charCodeAt(i);
  }
  return diff === 0;
}
