import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = path => readFileSync(path, "utf8");
const home = read("website/index.html");
const themeCss = read("website/sakina-home.css");
const themeJs = read("website/sakina-home.js");
const dashboard = read("website/dashboard/index.html");

test("Sakina homepage carries the Sanctuary Light identity", () => {
  assert.ok(home.includes("سَكِينَة"));
  assert.ok(home.includes("ضوء المحراب"));
  assert.ok(home.includes("sakina-home.css"));
  assert.ok(home.includes("sakina-home.js"));
});

test("primary navigation exposes exactly the three Sakina worlds", () => {
  const start = home.indexOf('<nav class="primary-nav"');
  const end = home.indexOf("</nav>", start);
  assert.notEqual(start, -1);
  assert.notEqual(end, -1);
  const nav = home.slice(start, end);
  for (const id of ['href="#mushaf"', 'href="#wird"', 'href="#prayer"']) {
    assert.ok(nav.includes(id), "Missing navigation destination: " + id);
  }
  assert.equal((nav.match(/<a\s/g) || []).length, 3);
});

test("automatic time palette and manual appearance modes are wired", () => {
  for (const period of ["dawn", "morning", "day", "sunset", "night", "tahajjud"]) {
    assert.ok(themeCss.includes('data-sakina-time="' + period + '"'));
  }
  assert.ok(themeCss.includes('data-sakina-theme="dark"'));
  assert.ok(themeCss.includes('data-sakina-theme="light"'));
  assert.ok(themeJs.includes('localStorage.getItem("sakina-theme-mode")'));
  assert.ok(themeJs.includes('mode==="auto"?"dark":mode==="dark"?"light":"auto"'));
});

test("private dashboard has noindex and uses the Sakina preview skin", () => {
  assert.ok(dashboard.includes('name="robots" content="noindex,nofollow"'));
  assert.ok(dashboard.includes("sakina-admin.css"));
  assert.ok(dashboard.includes('<div class="avatar">س</div>'));
  assert.ok(dashboard.includes('src="./admin.js"'));
});

test("public review APIs read and write only Sakina review tables", () => {
  const stats = read("functions/api/site-stats.js");
  const submit = read("functions/api/reviews.js");
  const list = read("functions/api/admin/reviews.js");
  const moderate = read("functions/api/admin/reviews/[id].js");
  assert.ok(stats.includes("FROM sakina_site_reviews"));
  assert.ok(stats.includes("FROM sakina_site_metrics"));
  assert.ok(submit.includes("INSERT INTO sakina_site_reviews"));
  assert.ok(list.includes("FROM sakina_site_reviews"));
  assert.ok(moderate.includes("UPDATE sakina_site_reviews"));
  for (const source of [stats, submit, list, moderate]) {
    assert.ok(!source.includes("FROM site_reviews"));
    assert.ok(!source.includes("INSERT INTO site_reviews"));
    assert.ok(!source.includes("UPDATE site_reviews"));
  }
});

test("local pending review storage is isolated from the Noor site", () => {
  const reviews = read("website/site-reviews.js");
  assert.ok(reviews.includes("sakina-pending-review-v1"));
  assert.ok(!reviews.includes("noor-pending-review-v1"));
});

test("Sakina release pages never distribute the archived Noor APK", () => {
  const pricing = read("website/pricing/index.html");
  const privacy = read("website/privacy/index.html");
  const release = read("website/download/index.html");
  for (const source of [pricing, privacy]) {
    assert.ok(!source.includes("noor-alabad.pages.dev/downloads/app-release.apk"));
    assert.ok(!source.includes("com.aistudio.nooralabad.qmrkzt"));
    assert.ok(source.includes('href="/download/"'));
  }
  assert.ok(release.includes("لم يصدر بعد"));
  assert.ok(!release.includes("downloads/app-release.apk"));
});

test("Sakina admin uses the live membership and plan API field names", () => {
  const admin = read("website/dashboard/admin.js");
  const membershipsApi = read("functions/api/admin/memberships.js");
  const plansApi = read("functions/api/admin/plans.js");
  const membershipActions = read("functions/api/admin/memberships/manage.js");
  assert.ok(membershipsApi.includes("{ summary, users: filtered, paymentGateway"));
  assert.ok(admin.includes("membershipsData.users"));
  assert.ok(admin.includes("membershipsData.summary"));
  assert.ok(admin.includes("item.planCode"));
  assert.ok(plansApi.includes("payload?.code"));
  assert.ok(plansApi.includes("payload.isActive"));
  assert.ok(admin.includes("plan.code"));
  assert.ok(admin.includes("plan.isActive"));
  assert.ok(admin.includes("code: planId"));
  assert.ok(admin.includes("isActive: card.querySelector"));
  assert.ok(membershipActions.includes("payload?.planCode"));
  assert.ok(membershipActions.includes("payload?.durationDays"));
  assert.ok(admin.includes("planCode: $(\"modal-plan-id\").value"));
  assert.ok(admin.includes("durationDays: daysRaw ? Number(daysRaw) : undefined"));
});

test("Sakina admin does not present Noor Firebase installations as Sakina analytics", () => {
  const admin = read("dashboard/admin.js");
  const previewAdmin = read("website/dashboard/admin.js");
  assert.equal(previewAdmin, admin);
  assert.ok(!admin.includes('collection(db, "installations")'));
  assert.ok(!admin.includes('collection(db, "usage_events")'));
  assert.ok(admin.includes("لا نعرض أرقام نور القديمة"));
  assert.ok(admin.includes("refreshPendingReviews()"));
});


test("preview site and private admin paths are excluded from indexing", () => {
  const robots = read("website/robots.txt");
  const headers = read("website/_headers");
  assert.ok(robots.includes("Disallow: /dashboard/"));
  assert.ok(headers.includes("/dashboard/*"));
  assert.ok(headers.includes("X-Robots-Tag: noindex, nofollow"));
  assert.ok(headers.includes("https://:version.noor-alabad-preview.pages.dev/*"));
});


test("Sakina sitemap includes the release page and excludes private admin routes", () => {
  const sitemap = read("website/sitemap.xml");
  assert.ok(sitemap.includes("https://noor-alabad.pages.dev/download/"));
  assert.ok(!sitemap.includes("/dashboard/"));
  assert.ok(!sitemap.includes("/admin/"));
});

test("Sakina production data migration is isolated and additive", () => {
  const migration = read("migrations/noor-alabad-public-site/0006_sakina_site_isolation.sql");
  assert.ok(migration.includes("CREATE TABLE IF NOT EXISTS sakina_site_reviews"));
  assert.ok(migration.includes("CREATE TABLE IF NOT EXISTS sakina_site_metrics"));
  assert.ok(migration.includes("idx_sakina_site_reviews_status_created"));
  assert.ok(!/\b(DROP|ALTER|DELETE|UPDATE|INSERT)\s+(TABLE|FROM|INTO)?\s*site_reviews\b/i.test(migration));
  assert.ok(!migration.includes("INSERT INTO sakina_site_reviews"));
  assert.ok(!migration.includes("INSERT INTO sakina_site_metrics"));
});


test("Sakina admin API preflight allows the production dashboard origin only", () => {
  const adminApi = read("functions/_lib/admin.js");
  const dashboardScript = read("website/dashboard/admin.js");
  assert.ok(adminApi.includes("origin === ADMIN_ORIGIN || origin === PUBLIC_ORIGIN"));
  assert.ok(adminApi.includes('headers["Access-Control-Allow-Origin"] = origin;'));
  assert.ok(adminApi.includes("status: origin === ADMIN_ORIGIN || origin === PUBLIC_ORIGIN ? 204 : 403"));
  assert.ok(!adminApi.includes("Access-Control-Allow-Origin: *"));
  assert.ok(dashboardScript.includes('API_BASE = IS_SAKINA_PREVIEW ? window.location.origin : "https://noor-alabad.pages.dev"'));
});


test("Sakina contact inbox uses its isolated table and supported statuses", () => {
  const migration = read("migrations/noor-alabad-public-site/0007_sakina_contact_messages.sql");
  const submit = read("functions/api/contact.js");
  const list = read("functions/api/admin/contact-messages.js");
  const update = read("functions/api/admin/contact-messages/[id].js");
  assert.ok(migration.includes("CREATE TABLE IF NOT EXISTS sakina_site_contact_messages"));
  assert.ok(migration.includes("CHECK (status IN ('NEW', 'READ', 'RESOLVED'))"));
  assert.ok(migration.includes("idx_sakina_contact_messages_status_created"));
  assert.ok(migration.includes("idx_sakina_contact_messages_ip_created"));
  assert.ok(submit.includes("FROM sakina_site_contact_messages"));
  assert.ok(submit.includes("INSERT INTO sakina_site_contact_messages"));
  assert.ok(list.includes("FROM sakina_site_contact_messages"));
  assert.ok(update.includes("UPDATE sakina_site_contact_messages"));
  for (const source of [submit, list, update]) {
    assert.ok(!source.includes("FROM contact_messages"));
    assert.ok(!source.includes("INTO contact_messages"));
    assert.ok(!source.includes("UPDATE contact_messages"));
  }
  const contactPageScript = read("website/legal-pages.js");
  const adminScript = read("website/dashboard/admin.js");
  assert.ok(contactPageScript.includes('fetch("/api/contact"'));
  assert.ok(adminScript.includes('/api/admin/contact-messages?status=NEW&limit=100'));
  assert.ok(adminScript.includes('read.dataset.messageStatus = "READ"'));
  assert.ok(adminScript.includes('resolved.dataset.messageStatus = "RESOLVED"'));
});


test("Sakina website account sign-in and pricing checkout handoff are wired", () => {
  const accountPage = read("website/account/index.html");
  const accountScript = read("website/account/account.js");
  const pricingPage = read("website/pricing/index.html");
  const pricingScript = read("website/pricing.js");
  const plansScript = read("website/legal-pages.js");
  assert.ok(accountPage.includes('id="google-signin-button"'));
  assert.ok(accountScript.includes("GoogleAuthProvider"));
  assert.ok(accountScript.includes("signInWithRedirect"));
  assert.ok(accountScript.includes("getIdToken") === false);
  assert.ok(pricingPage.includes('type="module" src="/pricing.js"'));
  assert.ok(plansScript.includes("action.dataset.planCode=plan.code"));
  assert.ok(pricingScript.includes('fetch("/api/payments/checkout"'));
  assert.ok(pricingScript.includes('"Authorization": "Bearer " + token'));
  assert.ok(pricingScript.includes("checkoutUrl"));
  assert.ok(pricingScript.includes("/account/?next="));
});


test("Dodo Payments foundation remains disabled until provider and secrets are configured", () => {
  const migration = read("migrations/noor-alabad-public-site/0008_dodo_payments_foundation.sql");
  const config = read("functions/_lib/dodo-payments.js");
  const gateway = read("functions/_lib/payments.js");
  const checkout = read("functions/api/payments/checkout.js");
  const webhook = read("functions/api/payments/webhook.js");
  assert.ok(migration.includes("CREATE TABLE IF NOT EXISTS payment_webhook_events"));
  assert.ok(migration.includes("'dodo', 'Dodo Payments', 'disabled', 0"));
  assert.ok(config.includes("https://test.dodopayments.com"));
  assert.ok(config.includes("https://live.dodopayments.com"));
  assert.ok(config.includes("webhook-id"));
  assert.ok(config.includes("webhook-signature"));
  assert.ok(config.includes("webhook-timestamp"));
  assert.ok(gateway.includes('provider.code === "dodo"'));
  assert.ok(gateway.includes("isDodoConfigurationReady(env, provider.mode)"));
  assert.ok(checkout.includes("createDodoCheckoutSession"));
  assert.ok(webhook.includes('eventType === "payment.succeeded"'));
  assert.ok(webhook.includes("await env.SITE_DB.batch"));
  assert.ok(webhook.includes("payment_webhook_events"));
  assert.ok(!webhook.includes("X-Payment-Signature"));
});


test("Dodo webhook reconciles full refunds and dispute outcomes idempotently", () => {
  const webhook = read("functions/api/payments/webhook.js");
  assert.ok(webhook.includes('eventType === "refund.succeeded"'));
  assert.ok(webhook.includes('DISPUTE_EVENTS.has(eventType)'));
  assert.ok(webhook.includes("data.is_partial === false"));
  assert.ok(webhook.includes('"chargeback_lost"'));
  assert.ok(webhook.includes('"Dodo payment " + paymentId'));
  assert.ok(webhook.includes("lifecycleTimestamp"));
  assert.ok(webhook.includes("acknowledgeDuplicate"));
  assert.ok(webhook.includes("json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId')"));
  assert.ok(webhook.includes("WHERE uid = ? AND note = ?"));
  assert.ok(!webhook.includes("eventType !== \"payment.succeeded\""));
});

test("Dodo webhook binds paid entitlements to a unique provider payment", () => {
  const webhook = read("functions/api/payments/webhook.js");
  assert.ok(webhook.includes("priorSummary.paymentId === paymentId"));
  assert.ok(webhook.includes("duplicatePayment: true"));
  assert.ok(webhook.includes("NOT EXISTS (SELECT 1 FROM payment_transactions WHERE provider_code = 'dodo' AND json_extract(CASE WHEN json_valid(raw_status_summary) THEN raw_status_summary ELSE '{}' END, '$.paymentId') = ?)"));
  assert.ok(webhook.includes('note = ?'));
  assert.ok(webhook.includes("membershipNote"));
});


test("Dodo webhook protects legacy payment summaries and records duplicate event IDs", () => {
  const webhook = read("functions/api/payments/webhook.js");
  assert.ok(webhook.includes("VALUES (?, 'dodo', ?, ?, 'processed', ?, ?)"));
  assert.ok(webhook.includes("json_valid(raw_status_summary)"));
  assert.ok(webhook.includes("transaction.status !== \"pending\""));
  assert.ok(webhook.includes("eventId.length > 200"));
});


test("Dodo dispute reversals restore only the matching unexpired entitlement", () => {
  const webhook = read("functions/api/payments/webhook.js");
  assert.ok(webhook.includes('const shouldRestore = disputeReversed && transaction.status === "chargeback_lost"'));
  assert.ok(webhook.includes("Dodo dispute resolved in merchant favor"));
  assert.ok(webhook.includes('revoked_reason = ?'));
  assert.ok(webhook.includes("(plan_code = 'lifetime' OR (expires_at IS NOT NULL AND expires_at > ?))"));
  assert.ok(webhook.includes('["disputed", "chargeback_lost"].includes(transaction.status)'));
});
