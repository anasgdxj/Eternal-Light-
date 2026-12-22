/** Google Play Developer API verification (service-account OAuth via WebCrypto, no dependencies). */
const SCOPE = "https://www.googleapis.com/auth/androidpublisher";
const DEFAULT_PRODUCTS = {
  monthly: { productId: "sakeenah_plus_monthly", type: "subs", basePlanId: "monthly" },
  yearly: { productId: "sakeenah_plus_yearly", type: "subs", basePlanId: "yearly" },
  lifetime: { productId: "sakeenah_plus_lifetime", type: "inapp" }
};

export function playProductMap(env) {
  try {
    const parsed = env?.PLAY_PRODUCT_MAP_JSON ? JSON.parse(env.PLAY_PRODUCT_MAP_JSON) : null;
    if (parsed && typeof parsed === "object") return { ...DEFAULT_PRODUCTS, ...parsed };
  } catch (_) {}
  return DEFAULT_PRODUCTS;
}

export function playConfigured(env) {
  return env?.PLAY_BILLING_ENABLED === "true" && Boolean(env?.GOOGLE_PLAY_PACKAGE_NAME) && Boolean(env?.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON);
}

function b64url(bytes) {
  let s = "";
  const arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (const b of arr) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function pemToDer(pem) {
  const body = pem.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const bin = atob(body);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i += 1) out[i] = bin.charCodeAt(i);
  return out.buffer;
}

export async function getPlayAccessToken(env, fetchImpl = fetch, nowSec = Math.floor(Date.now() / 1000)) {
  const sa = JSON.parse(env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON);
  const enc = new TextEncoder();
  const header = b64url(enc.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claim = b64url(enc.encode(JSON.stringify({
    iss: sa.client_email, scope: SCOPE, aud: sa.token_uri || "https://oauth2.googleapis.com/token", iat: nowSec, exp: nowSec + 3000
  })));
  const key = await crypto.subtle.importKey("pkcs8", pemToDer(sa.private_key), { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, enc.encode(`${header}.${claim}`));
  const res = await fetchImpl(sa.token_uri || "https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: `${header}.${claim}.${b64url(sig)}` })
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok || !json.access_token) throw new Error("Google OAuth failed.");
  return json.access_token;
}

/**
 * Verifies a purchase token. Returns { valid, planCode, expiresAt, orderId, reason }.
 * Subscriptions use subscriptionsv2 (must be ACTIVE / grace); one-time products must be PURCHASED.
 */
export async function verifyPlayPurchase(env, { planCode, purchaseToken }, fetchImpl = fetch, nowMs = Date.now()) {
  const product = playProductMap(env)[planCode];
  if (!product) return { valid: false, reason: "unknown_plan" };
  const pkg = encodeURIComponent(env.GOOGLE_PLAY_PACKAGE_NAME);
  const token = encodeURIComponent(purchaseToken);
  const access = await getPlayAccessToken(env, fetchImpl);
  const headers = { Authorization: `Bearer ${access}` };

  if (product.type === "subs") {
    const res = await fetchImpl(`https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${pkg}/purchases/subscriptionsv2/tokens/${token}`, { headers });
    if (!res.ok) return { valid: false, reason: `play_http_${res.status}` };
    const data = await res.json();
    const item = (data.lineItems || []).find(li => li.productId === product.productId);
    if (!item) return { valid: false, reason: "product_mismatch" };
    const okStates = ["SUBSCRIPTION_STATE_ACTIVE", "SUBSCRIPTION_STATE_IN_GRACE_PERIOD", "SUBSCRIPTION_STATE_CANCELED"];
    const expiry = item.expiryTime ? Date.parse(item.expiryTime) : NaN;
    if (!okStates.includes(data.subscriptionState) || !Number.isFinite(expiry) || expiry <= nowMs) {
      return { valid: false, reason: `state_${data.subscriptionState || "unknown"}` };
    }
    return { valid: true, planCode, expiresAt: new Date(expiry).toISOString(), orderId: data.latestOrderId || null, linkedToken: data.linkedPurchaseToken || null };
  }

  const res = await fetchImpl(`https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${pkg}/purchases/products/${encodeURIComponent(product.productId)}/tokens/${token}`, { headers });
  if (!res.ok) return { valid: false, reason: `play_http_${res.status}` };
  const data = await res.json();
  if (data.purchaseState !== 0) return { valid: false, reason: `purchase_state_${data.purchaseState}` };
  return { valid: true, planCode, expiresAt: null, orderId: data.orderId || null };
}
