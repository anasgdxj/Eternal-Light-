/** Stripe Checkout (hosted page) adapter. Cards, Apple/Google Pay and local methods are chosen by Stripe. */
const API = "https://api.stripe.com/v1";

export function stripeConfigured(env) {
  return typeof env?.STRIPE_SECRET_KEY === "string" && /^(sk|rk)_(live|test)_/.test(env.STRIPE_SECRET_KEY);
}

export function stripeMode(env) {
  return String(env?.STRIPE_SECRET_KEY || "").includes("_live_") ? "live" : "sandbox";
}

function form(data) {
  const body = new URLSearchParams();
  for (const [k, v] of Object.entries(data)) if (v !== undefined && v !== null) body.append(k, String(v));
  return body;
}

export async function createStripeCheckoutSession(env, { plan, uid, email, successUrl, cancelUrl, fetchImpl = fetch }) {
  const recurring = plan.billingCycle === "monthly" ? "month" : plan.billingCycle === "yearly" ? "year" : null;
  const data = {
    mode: recurring ? "subscription" : "payment",
    "line_items[0][quantity]": 1,
    "line_items[0][price_data][currency]": String(plan.currency).toLowerCase(),
    "line_items[0][price_data][unit_amount]": plan.priceCents,
    "line_items[0][price_data][product_data][name]": `${plan.nameEn}`,
    client_reference_id: uid,
    "metadata[uid]": uid,
    "metadata[plan_code]": plan.code,
    success_url: successUrl,
    cancel_url: cancelUrl
  };
  if (recurring) {
    data["line_items[0][price_data][recurring][interval]"] = recurring;
    data["subscription_data[metadata][uid]"] = uid;
    data["subscription_data[metadata][plan_code]"] = plan.code;
  } else {
    data["payment_intent_data[metadata][uid]"] = uid;
    data["payment_intent_data[metadata][plan_code]"] = plan.code;
  }
  if (email) data.customer_email = email;

  const res = await fetchImpl(`${API}/checkout/sessions`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${env.STRIPE_SECRET_KEY}`,
      "Content-Type": "application/x-www-form-urlencoded",
      "Idempotency-Key": crypto.randomUUID()
    },
    body: form(data)
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok || !json.id || !json.url) {
    const err = new Error(json?.error?.message || `Stripe HTTP ${res.status}`);
    err.status = res.status;
    throw err;
  }
  return { sessionId: json.id, url: json.url };
}

function hex(buf) {
  return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, "0")).join("");
}

/** Verifies the `Stripe-Signature` header (t=timestamp,v1=hmac) with a replay tolerance. */
export async function verifyStripeSignature(rawBody, header, secret, { toleranceSec = 300, nowMs = Date.now() } = {}) {
  if (!secret || !header || typeof rawBody !== "string") return false;
  const parts = header.split(",").map(p => p.trim().split("="));
  const t = parts.find(p => p[0] === "t")?.[1];
  const sigs = parts.filter(p => p[0] === "v1").map(p => p[1]);
  if (!t || !sigs.length || !/^\d+$/.test(t)) return false;
  if (Math.abs(nowMs / 1000 - Number(t)) > toleranceSec) return false;
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey("raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const expected = hex(await crypto.subtle.sign("HMAC", key, enc.encode(`${t}.${rawBody}`)));
  return sigs.some(sig => {
    if (sig.length !== expected.length) return false;
    let diff = 0;
    for (let i = 0; i < expected.length; i += 1) diff |= expected.charCodeAt(i) ^ sig.charCodeAt(i);
    return diff === 0;
  });
}
