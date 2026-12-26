import { PAID_PLANS, writeAuditLog } from "./membership.js";
import { isDodoConfigurationReady } from "./dodo-payments.js";

export async function resolvePaymentGatewayState(env, db) {
  const envEnabled = env?.PAYMENT_GATEWAY_ENABLED === "true";
  let provider = { code: "international_gateway", display_name: "International Payment Gateway (Pending Official Activation)", mode: "disabled", supported_currencies: ["USD", "EUR", "TRY"] };
  if (db) {
    try {
      const row = await db.prepare("SELECT code, display_name, mode, supported_currencies FROM payment_providers WHERE is_default = 1 LIMIT 1").first();
      if (row) {
        let currencies = ["USD", "EUR", "TRY"];
        try {
          const parsed = JSON.parse(row.supported_currencies || "[]");
          if (Array.isArray(parsed) && parsed.length) currencies = parsed;
        } catch (_) {}
        provider = { code: row.code, display_name: row.display_name, mode: row.mode, supported_currencies: currencies };
      }
    } catch (_) {}
  }
  const enabled = envEnabled && provider.code === "dodo" && isDodoConfigurationReady(env, provider.mode);
  return {
    enabled,
    mode: enabled ? provider.mode : "disabled",
    providerCode: provider.code,
    providerDisplayName: provider.display_name,
    supportedCurrencies: provider.supported_currencies,
    noticeAr: "الدفع الإلكتروني معطّل حالياً حتى اعتماد حساب التاجر وإكمال إعدادات Dodo Payments.",
    noticeEn: "Online payments remain disabled until Dodo Payments merchant approval and configuration are complete."
  };
}

export async function recordBlockedCheckoutAttempt(db, uid, planCode, providerCode, nowIso = new Date().toISOString()) {
  if (!db || !uid) return;
  const safePlan = PAID_PLANS.includes(planCode) ? planCode : "monthly";
  const txId = crypto.randomUUID();
  await db.prepare(
    `INSERT INTO payment_transactions (
      id, uid, provider_code, plan_code, amount_cents, currency, status, raw_status_summary, created_at
    ) VALUES (?, ?, ?, ?, 0, 'USD', 'disabled_rejected', 'Checkout blocked: payment gateway is disabled', ?)`
  ).bind(txId, uid, providerCode || "international_gateway", safePlan, nowIso).run();
  await writeAuditLog(db, {
    targetUid: uid, actorUid: uid, actorRole: "user", action: "payment_blocked",
    newPlan: safePlan, newStatus: "disabled_rejected",
    reason: "Checkout attempted while payment gateway is disabled",
    metadata: { providerCode: providerCode || "international_gateway" }, createdAt: nowIso
  });
}
