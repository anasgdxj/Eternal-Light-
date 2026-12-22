import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";

import { createD1Adapter } from "./_d1_adapter.mjs";
import * as plans from "../functions/api/plans.js";
import * as checkout from "../functions/api/payments/checkout.js";
import * as webhook from "../functions/api/payments/webhook.js";
import * as redeem from "../functions/api/payments/redeem.js";
import * as playVerify from "../functions/api/payments/play/verify.js";
import * as manual from "../functions/api/payments/manual-request.js";
import * as adminCodes from "../functions/api/admin/redeem-codes.js";
import * as adminPayments from "../functions/api/admin/payments.js";
import { computeNextExpiry } from "../functions/_lib/fulfillment.js";
import { verifyStripeSignature } from "../functions/_lib/providers/stripe.js";

const users = {
  "tok-1": { ok: true, uid: "uid_1", email: "a@x.app", displayName: "A" },
  "tok-2": { ok: true, uid: "uid_2", email: "b@x.app", displayName: "B" }
};
const baseEnv = db => ({
  SITE_DB: db,
  async __TEST_AUTH_VERIFIER(t) { return users[t] || { ok: false, status: 401, error: "bad" }; },
  async __TEST_ADMIN_VERIFIER(t) { return t === "tok-admin" ? { ok: true, uid: "uid_admin" } : { ok: false, status: 403 }; }
});
const req = (url, { method = "POST", token, body, headers = {} } = {}) =>
  new Request(url, { method, headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}), ...headers }, body: body === undefined ? undefined : typeof body === "string" ? body : JSON.stringify(body) });

function freshDb(t) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "plus-pay-"));
  t.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  const db = createD1Adapter(path.join(dir, "t.sqlite"));
  for (const f of ["0001_public_site", "0002_anasqor_plus", "0006_payment_channels"]) {
    db.execScript(fs.readFileSync(path.resolve(`migrations/noor-alabad-public-site/${f}.sql`), "utf8"));
  }
  return db;
}
const membership = async (db, uid) => db.prepare("SELECT * FROM memberships WHERE uid = ?").bind(uid).first();

async function stripeSign(body, secret, ts = Math.floor(Date.now() / 1000)) {
  const sig = crypto.createHmac("sha256", secret).update(`${ts}.${body}`).digest("hex");
  return `t=${ts},v1=${sig}`;
}

test("computeNextExpiry stacks active time and starts fresh when expired", () => {
  const now = new Date("2026-01-01T00:00:00Z");
  const stacked = computeNextExpiry({ planCode: "monthly", currentPlan: "monthly", currentStatus: "active", currentExpiresAt: "2026-01-11T00:00:00Z", now });
  assert.equal(stacked, "2026-02-10T00:00:00.000Z");
  const fresh = computeNextExpiry({ planCode: "yearly", currentPlan: "monthly", currentStatus: "expired", currentExpiresAt: "2025-01-01T00:00:00Z", now });
  assert.equal(fresh, "2027-01-01T00:00:00.000Z");
  assert.equal(computeNextExpiry({ planCode: "lifetime", now }), null);
});

test("plans expose honest payment methods: everything off except activation codes", async t => {
  const db = freshDb(t);
  const res = await plans.onRequestGet({ request: req("https://x/api/plans", { method: "GET" }), env: baseEnv(db) });
  const json = await res.json();
  const byId = Object.fromEntries(json.paymentMethods.map(m => [m.id, m]));
  assert.equal(byId.play_billing.enabled, false);
  assert.equal(byId.hosted_card.enabled, false);
  assert.equal(byId.manual_transfer.enabled, false);
  assert.equal(byId.redeem_code.enabled, true);
});

test("activation codes: single use, per-user once, hashed at rest, rate limited", async t => {
  const db = freshDb(t);
  const env = baseEnv(db);
  const created = await (await adminCodes.onRequestPost({ request: req("https://x/api/admin/redeem-codes", { token: "tok-admin", body: { planCode: "yearly", count: 2 } }), env })).json();
  assert.equal(created.codes.length, 2);
  const [c1] = created.codes;
  const stored = await db.prepare("SELECT code_hash FROM redeem_codes").all();
  assert.ok(stored.results.every(r => /^[0-9a-f]{64}$/.test(r.code_hash)));
  assert.ok(!JSON.stringify(stored).includes(c1.replace(/-/g, "").slice(3)));

  const ok = await redeem.onRequestPost({ request: req("https://x/api/payments/redeem", { token: "tok-1", body: { code: c1.toLowerCase() } }), env });
  assert.equal(ok.status, 200);
  assert.equal((await membership(db, "uid_1")).plan_code, "yearly");
  const again = await redeem.onRequestPost({ request: req("https://x/api/payments/redeem", { token: "tok-1", body: { code: c1 } }), env });
  assert.equal(again.status, 409);
  const other = await redeem.onRequestPost({ request: req("https://x/api/payments/redeem", { token: "tok-2", body: { code: c1 } }), env });
  assert.equal(other.status, 409);
  assert.equal((await other.json()).code, "CODE_EXHAUSTED");
  assert.equal((await membership(db, "uid_2"))?.plan_code ?? "free", "free");

  let last;
  for (let i = 0; i < 10; i += 1) {
    last = await redeem.onRequestPost({ request: req("https://x/api/payments/redeem", { token: "tok-2", body: { code: "SKN-AAAA-BBBB-CCCC-DDDD" } }), env });
  }
  assert.equal(last.status, 429);
  const noAuth = await redeem.onRequestPost({ request: req("https://x/api/payments/redeem", { body: { code: c1 } }), env });
  assert.equal(noAuth.status, 401);
});

test("Stripe hosted checkout + signed webhook grant exactly once and reject tampering", async t => {
  const db = freshDb(t);
  const env = { ...baseEnv(db), PAYMENT_GATEWAY_ENABLED: "true", STRIPE_SECRET_KEY: "sk_test_abc", STRIPE_WEBHOOK_SECRET: "whsec_test" };
  let seen;
  const fetchImpl = async (url, init) => {
    seen = { url, body: String(init.body) };
    return new Response(JSON.stringify({ id: "cs_test_1", url: "https://checkout.stripe.com/c/pay/cs_test_1" }), { status: 200 });
  };
  const res = await checkout.onRequestPost({ request: req("https://x/api/payments/checkout", { token: "tok-1", body: { planCode: "monthly" } }), env, fetchImpl });
  const json = await res.json();
  assert.equal(json.ok, true);
  assert.match(json.checkoutUrl, /^https:\/\/checkout\.stripe\.com\//);
  assert.match(seen.body, /unit_amount%5D=299/);
  assert.match(seen.body, /cancel_url=https%3A%2F%2Fnoor-alabad\.pages\.dev/);

  const bad = await checkout.onRequestPost({ request: req("https://x/api/payments/checkout", { token: "tok-1", body: { planCode: "monthly", cardNumber: "4242" } }), env, fetchImpl });
  assert.equal(bad.status, 400);

  const event = id => JSON.stringify({ id, type: "invoice.paid", data: { object: { id: "in_1", amount_paid: 299, currency: "usd", parent: { subscription_details: { metadata: { uid: "uid_1", plan_code: "monthly" } } } } } });
  const send = async (body, sig) => webhook.onRequestPost({ request: new Request("https://x/api/payments/webhook", { method: "POST", headers: { "Stripe-Signature": sig }, body }), env });

  assert.equal((await send(event("evt_1"), "t=1,v1=deadbeef")).status, 401);
  const body1 = event("evt_1");
  assert.equal((await send(body1, await stripeSign(body1, "whsec_test"))).status, 200);
  const m1 = await membership(db, "uid_1");
  assert.equal(m1.status, "active");
  const exp1 = m1.expires_at;
  const dup = await send(body1, await stripeSign(body1, "whsec_test"));
  assert.equal((await dup.json()).duplicate, true);
  assert.equal((await membership(db, "uid_1")).expires_at, exp1);

  const cheap = JSON.stringify({ id: "evt_2", type: "invoice.paid", data: { object: { id: "in_2", amount_paid: 1, currency: "usd", parent: { subscription_details: { metadata: { uid: "uid_1", plan_code: "lifetime" } } } } } });
  await send(cheap, await stripeSign(cheap, "whsec_test"));
  assert.equal((await membership(db, "uid_1")).plan_code, "monthly");

  assert.equal(await verifyStripeSignature(body1, await stripeSign(body1, "whsec_test", 1), "whsec_test"), false);
});

test("Google Play purchases are verified server-side and bound to one account", async t => {
  const db = freshDb(t);
  const { privateKey } = crypto.generateKeyPairSync("rsa", { modulusLength: 2048 });
  const pem = privateKey.export({ type: "pkcs8", format: "pem" });
  const env = {
    ...baseEnv(db),
    PLAY_BILLING_ENABLED: "true",
    GOOGLE_PLAY_PACKAGE_NAME: "com.aistudio.nooralabad.qmrkzt",
    GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify({ client_email: "svc@x.iam.gserviceaccount.com", private_key: pem })
  };
  const future = new Date(Date.now() + 20 * 86400000).toISOString();
  const calls = [];
  const fetchImpl = async url => {
    calls.push(String(url));
    if (String(url).includes("oauth2")) return new Response(JSON.stringify({ access_token: "tok" }), { status: 200 });
    if (String(url).includes("subscriptionsv2")) {
      return new Response(JSON.stringify({ subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", latestOrderId: "GPA.1", lineItems: [{ productId: "sakeenah_plus_monthly", expiryTime: future }] }), { status: 200 });
    }
    return new Response("{}", { status: 404 });
  };
  const token = "t".repeat(60);
  const ok = await playVerify.onRequestPost({ request: req("https://x/api/payments/play/verify", { token: "tok-1", body: { planCode: "monthly", purchaseToken: token } }), env, fetchImpl });
  assert.equal(ok.status, 200);
  const m = await membership(db, "uid_1");
  assert.equal(m.status, "active");
  assert.equal(m.expires_at, future);
  const stolen = await playVerify.onRequestPost({ request: req("https://x/api/payments/play/verify", { token: "tok-2", body: { planCode: "monthly", purchaseToken: token } }), env, fetchImpl });
  assert.equal(stolen.status, 409);
  const wrongPlan = await playVerify.onRequestPost({ request: req("https://x/api/payments/play/verify", { token: "tok-2", body: { planCode: "lifetime", purchaseToken: "u".repeat(60) } }), env, fetchImpl });
  assert.equal(wrongPlan.status, 402);
  const off = await playVerify.onRequestPost({ request: req("https://x/api/payments/play/verify", { token: "tok-1", body: { planCode: "monthly", purchaseToken: token } }), env: { ...env, PLAY_BILLING_ENABLED: "false" }, fetchImpl });
  assert.equal(off.status, 503);
});

test("manual transfers need admin approval before any access is granted", async t => {
  const db = freshDb(t);
  const env = { ...baseEnv(db), MANUAL_PAYMENT_OPTIONS_JSON: JSON.stringify([{ id: "usdt_trc20", labelEn: "USDT", instructionsEn: "Send to X" }]) };
  const r = await manual.onRequestPost({ request: req("https://x/api/payments/manual-request", { token: "tok-1", body: { optionId: "usdt_trc20", planCode: "yearly", reference: "TX123456" } }), env });
  assert.equal(r.status, 200);
  const { requestId } = await r.json();
  assert.equal((await membership(db, "uid_1")).status, "free");
  const bad = await manual.onRequestPost({ request: req("https://x/api/payments/manual-request", { token: "tok-1", body: { optionId: "nope", planCode: "yearly", reference: "TX123456" } }), env });
  assert.equal(bad.status, 503);
  const denied = await adminPayments.onRequestPost({ request: req("https://x/api/admin/payments", { token: "tok-1", body: { requestId, decision: "approve" } }), env });
  assert.equal(denied.status, 403);
  const approved = await adminPayments.onRequestPost({ request: req("https://x/api/admin/payments", { token: "tok-admin", body: { requestId, decision: "approve" } }), env });
  assert.equal(approved.status, 200);
  assert.equal((await membership(db, "uid_1")).plan_code, "yearly");
  const twice = await adminPayments.onRequestPost({ request: req("https://x/api/admin/payments", { token: "tok-admin", body: { requestId, decision: "approve" } }), env });
  assert.equal(twice.status, 409);
});
