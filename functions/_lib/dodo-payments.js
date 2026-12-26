const TEST_API = "https://test.dodopayments.com";
const LIVE_API = "https://live.dodopayments.com";
const PRODUCT_KEYS = { monthly: "DODO_PRODUCT_MONTHLY", yearly: "DODO_PRODUCT_YEARLY", lifetime: "DODO_PRODUCT_LIFETIME" };

export function getDodoProductId(env, planCode) {
  const key = PRODUCT_KEYS[planCode];
  const value = key ? String(env?.[key] || "").trim() : "";
  return value.length >= 6 && value.length <= 160 ? value : "";
}

export function isDodoConfigurationReady(env, mode) {
  const key = String(env?.DODO_PAYMENTS_API_KEY || "").trim();
  const webhook = String(env?.DODO_PAYMENTS_WEBHOOK_KEY || "").trim();
  const prefix = mode === "sandbox" ? "dodo_test_" : mode === "live" ? "dodo_live_" : "";
  return Boolean(prefix && key.startsWith(prefix) && webhook.length >= 16 &&
    ["monthly", "yearly", "lifetime"].every(plan => getDodoProductId(env, plan)));
}

export async function createDodoCheckoutSession({ env, mode, planCode, transactionId, uid, email, displayName }) {
  if (!isDodoConfigurationReady(env, mode)) throw new Error("Dodo Payments credentials or product IDs are incomplete.");
  const productId = getDodoProductId(env, planCode);
  const base = mode === "sandbox" ? TEST_API : mode === "live" ? LIVE_API : "";
  if (!base || !productId) throw new Error("Dodo Payments product or mode is not configured.");

  const response = await fetch(base + "/checkouts", {
    method: "POST",
    headers: {
      "Authorization": "Bearer " + env.DODO_PAYMENTS_API_KEY,
      "Content-Type": "application/json",
      "Accept": "application/json",
      "Idempotency-Key": transactionId
    },
    body: JSON.stringify({
      product_cart: [{ product_id: productId, quantity: 1 }],
      customer: { email, ...(displayName ? { name: displayName } : {}) },
      return_url: "https://noor-alabad.pages.dev/pricing/?checkout=complete",
      cancel_url: "https://noor-alabad.pages.dev/pricing/?checkout=cancelled",
      session_expires_in_minutes: 60,
      customization: { force_language: "ar" },
      feature_flags: { require_terms_acceptance: true },
      metadata: { sakina_uid: uid, sakina_plan_code: planCode, sakina_transaction_id: transactionId }
    })
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error((String(result?.message || "Dodo Payments rejected the checkout request.")).slice(0, 240));
  const sessionId = String(result.session_id || "").trim();
  const checkoutUrl = String(result.checkout_url || "").trim();
  if (!sessionId || !checkoutUrl) throw new Error("Dodo Payments returned an incomplete checkout session.");
  let parsed;
  try { parsed = new URL(checkoutUrl); } catch { throw new Error("Invalid Dodo checkout URL."); }
  if (parsed.protocol !== "https:" || !parsed.hostname.endsWith(".dodopayments.com")) throw new Error("Untrusted Dodo checkout URL.");
  return { sessionId, checkoutUrl: parsed.href };
}

function secretBytes(secret) {
  const value = String(secret || "").trim();
  if (!value) return null;
  if (!value.startsWith("whsec_")) return new TextEncoder().encode(value);
  try {
    const binary = atob(value.slice(6).replace(/-/g, "+").replace(/_/g, "/"));
    return Uint8Array.from(binary, char => char.charCodeAt(0));
  } catch { return null; }
}

function constantTimeEqual(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export async function verifyDodoWebhookSignature(rawBody, headers, secret, nowMs = Date.now()) {
  const id = String(headers.get("webhook-id") || "").trim();
  const timestamp = String(headers.get("webhook-timestamp") || "").trim();
  const signatureHeader = String(headers.get("webhook-signature") || "").trim();
  const seconds = Number(timestamp);
  const keyBytes = secretBytes(secret);
  if (!id || id.length > 200 || !/^\d+$/.test(timestamp) || !signatureHeader || !keyBytes) return false;
  if (!Number.isFinite(seconds) || Math.abs(Math.floor(nowMs / 1000) - seconds) > 300) return false;
  try {
    const key = await crypto.subtle.importKey("raw", keyBytes, { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
    const signed = id + "." + timestamp + "." + rawBody;
    const digest = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(signed)));
    const expected = btoa(String.fromCharCode(...digest));
    return signatureHeader.split(/\s+/).some(token => {
      const comma = token.indexOf(",");
      return comma > 0 && token.slice(0, comma) === "v1" && constantTimeEqual(token.slice(comma + 1), expected);
    });
  } catch { return false; }
}

export async function sha256Hex(value) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return [...new Uint8Array(digest)].map(byte => byte.toString(16).padStart(2, "0")).join("");
}
