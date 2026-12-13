import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";

import * as plansEndpoint from "../functions/api/plans.js";
import * as meEndpoint from "../functions/api/membership/me.js";
import * as syncEndpoint from "../functions/api/membership/sync.js";
import * as checkoutEndpoint from "../functions/api/payments/checkout.js";
import * as webhookEndpoint from "../functions/api/payments/webhook.js";
import * as adminMembershipsEndpoint from "../functions/api/admin/memberships.js";
import * as adminManageEndpoint from "../functions/api/admin/memberships/manage.js";
import * as adminAuditEndpoint from "../functions/api/admin/audit-logs.js";
import * as adminPlansEndpoint from "../functions/api/admin/plans.js";

/**
 * Lightweight Cloudflare D1-compatible SQLite adapter backed by Python's built-in sqlite3 module
 * for deterministic parameterized query execution in Node tests.
 */
function createD1Adapter(dbPath) {
  const pyRunner = `
import json, sqlite3, sys
payload = json.loads(sys.stdin.read())
conn = sqlite3.connect(payload["db"])
conn.row_factory = sqlite3.Row
conn.execute("PRAGMA foreign_keys = ON")
cur = conn.cursor()
mode = payload["mode"]
sql = payload["sql"]
params = payload.get("params", [])
if mode == "exec":
    conn.executescript(sql)
    conn.commit()
    print(json.dumps({"ok": True}))
else:
    cur.execute(sql, params)
    if mode == "first":
        row = cur.fetchone()
        print(json.dumps({"row": dict(row) if row else None}))
    elif mode == "all":
        rows = [dict(r) for r in cur.fetchall()]
        print(json.dumps({"results": rows}))
    elif mode == "run":
        conn.commit()
        print(json.dumps({"changes": cur.rowcount}))
conn.close()
`;

  function execPy(mode, sql, params = []) {
    const out = execFileSync("python3", ["-c", pyRunner], {
      input: JSON.stringify({ db: dbPath, mode, sql, params }),
      encoding: "utf8"
    });
    return JSON.parse(out);
  }

  return {
    execScript(sql) {
      return execPy("exec", sql);
    },
    prepare(sql) {
      let boundParams = [];
      const stmt = {
        bind(...args) {
          boundParams = args.map(v => (v === undefined ? null : v));
          return stmt;
        },
        async first() {
          return execPy("first", sql, boundParams).row;
        },
        async all() {
          return { results: execPy("all", sql, boundParams).results };
        },
        async run() {
          const res = execPy("run", sql, boundParams);
          return { success: true, meta: { changes: res.changes } };
        }
      };
      return stmt;
    }
  };
}

function makeEnv(db) {
  const users = {
    "token-user-1": { ok: true, uid: "uid_user_1", email: "user1@anasqor.app", displayName: "أنس", emailVerified: true },
    "token-user-2": { ok: true, uid: "uid_user_2", email: "user2@anasqor.app", displayName: "خالد", emailVerified: true },
    "token-admin": { ok: true, uid: "uid_admin", email: "admin@anasqor.app", displayName: "المشرف", emailVerified: true }
  };

  return {
    SITE_DB: db,
    PAYMENT_GATEWAY_ENABLED: "false",
    async __TEST_AUTH_VERIFIER(token) {
      return users[token] || { ok: false, status: 401, error: "Invalid token" };
    },
    async __TEST_ADMIN_VERIFIER(token) {
      if (token === "token-admin") return { ok: true, uid: "uid_admin", email: "admin@anasqor.app" };
      if (users[token]) return { ok: false, status: 403 };
      return { ok: false, status: 401 };
    }
  };
}

function req(url, { method = "GET", token, origin, body } = {}) {
  const headers = new Headers();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (origin) headers.set("Origin", origin);
  if (body !== undefined) headers.set("Content-Type", "application/json");
  return new Request(url, {
    method,
    headers,
    body: body !== undefined ? (typeof body === "string" ? body : JSON.stringify(body)) : undefined
  });
}

test("ANASQOR PLUS end-to-end membership lifecycle, auth boundaries, cloud sync & payment safety", async t => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "anasqor-plus-test-"));
  const dbPath = path.join(tmpDir, "test.sqlite");
  const db = createD1Adapter(dbPath);

  t.after(() => {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  });

  // Apply both migrations cleanly
  const m1 = fs.readFileSync(path.resolve("migrations/noor-alabad-public-site/0001_public_site.sql"), "utf8");
  const m2 = fs.readFileSync(path.resolve("migrations/noor-alabad-public-site/0002_anasqor_plus.sql"), "utf8");
  db.execScript(m1);
  db.execScript(m2);

  const env = makeEnv(db);

  // 1. Public plans endpoint works & paymentGateway defaults strictly disabled
  {
    const res = await plansEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/plans"),
      env
    });
    assert.equal(res.status, 200);
    const data = await res.json();
    assert.equal(data.plans.length, 4);
    assert.deepEqual(data.plans.map(p => p.code), ["free", "monthly", "yearly", "lifetime"]);
    assert.equal(data.paymentGateway.enabled, false);
    assert.equal(data.paymentGateway.mode, "disabled");
    assert.equal(data.freeEntitlements.coreQuran, true);
    assert.equal(data.freeEntitlements.cloudBackupSync, false);
    assert.equal(data.plusEntitlements.cloudBackupSync, true);
  }

  // 2. Unauthenticated requests rejected cleanly (401)
  {
    const resMe = await meEndpoint.onRequestGet({ request: req("https://noor-alabad.pages.dev/api/membership/me"), env });
    assert.equal(resMe.status, 401);

    const resAdmin = await adminMembershipsEndpoint.onRequestGet({ request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships"), env });
    assert.equal(resAdmin.status, 401);
  }

  // 3. Regular user cannot access admin endpoints (403)
  {
    const res = await adminMembershipsEndpoint.onRequestGet({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships", { token: "token-user-1" }),
      env
    });
    assert.equal(res.status, 403);

    const resManage = await adminManageEndpoint.onRequestPost({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships/manage", {
        method: "POST",
        token: "token-user-1",
        body: { uid: "uid_user_1", action: "grant", planCode: "lifetime", reason: "self hack" }
      }),
      env
    });
    assert.equal(resManage.status, 403);
  }

  // 4. First login creates Free membership & blocks cloud sync (403 PLUS_REQUIRED)
  {
    const resMe = await meEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/me", { token: "token-user-1" }),
      env
    });
    assert.equal(resMe.status, 200);
    const body = await resMe.json();
    assert.equal(body.membership.planCode, "free");
    assert.equal(body.membership.effectiveStatus, "free");
    assert.equal(body.membership.isPlus, false);
    assert.equal(body.entitlements.cloudBackupSync, false);
    assert.equal(body.entitlements.maxCustomReminders, 2);

    const resSyncPut = await syncEndpoint.onRequestPut({
      request: req("https://noor-alabad.pages.dev/api/membership/sync", {
        method: "PUT",
        token: "token-user-1",
        body: { lastReadSurahId: 18, lastReadAyahNumber: 10 }
      }),
      env
    });
    assert.equal(resSyncPut.status, 403);
    const syncErr = await resSyncPut.json();
    assert.equal(syncErr.code, "PLUS_REQUIRED");
  }

  // 5. Admin grants Monthly PLUS -> /api/membership/me & /api/membership/sync succeed + audit logged
  {
    const grantRes = await adminManageEndpoint.onRequestPost({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships/manage", {
        method: "POST",
        token: "token-admin",
        body: { uid: "uid_user_1", action: "grant", planCode: "monthly", durationDays: 30, reason: "دعم تجريبي موثق" }
      }),
      env
    });
    assert.equal(grantRes.status, 200);
    const grantBody = await grantRes.json();
    assert.equal(grantBody.membership.isPlus, true);
    assert.equal(grantBody.membership.planCode, "monthly");

    const meRes = await meEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/me", { token: "token-user-1" }),
      env
    });
    const meBody = await meRes.json();
    assert.equal(meBody.membership.isPlus, true);
    assert.equal(meBody.entitlements.cloudBackupSync, true);
    assert.equal(meBody.entitlements.maxCustomReminders, 100);

    const putSync = await syncEndpoint.onRequestPut({
      request: req("https://noor-alabad.pages.dev/api/membership/sync", {
        method: "PUT",
        token: "token-user-1",
        body: {
          lastReadSurahId: 36,
          lastReadAyahNumber: 58,
          khatmahTargetDays: 15,
          completedKhatmahJuz: [1, 2, 16, 99],
          favoriteSurahIds: [1, 36],
          favoriteAsmaIds: [1, 5],
          bookmarkedAyahKeys: ["36:58", "bad-key"],
          dhikrLifetimeCount: 330
        }
      }),
      env
    });
    assert.equal(putSync.status, 200);

    const getSync = await syncEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/sync", { token: "token-user-1" }),
      env
    });
    assert.equal(getSync.status, 200);
    const syncData = await getSync.json();
    assert.equal(syncData.hasSnapshot, true);
    assert.equal(syncData.snapshot.lastReadSurahId, 36);
    assert.deepEqual(syncData.snapshot.completedKhatmahJuz, [1, 2, 16]);
    assert.deepEqual(syncData.snapshot.bookmarkedAyahKeys, ["36:58"]);
  }

  // 6. Server automatic expiration check disables expired subscription & records expire_sync audit log
  {
    const pastIso = new Date(Date.now() - 3600_000).toISOString();
    await db
      .prepare("UPDATE memberships SET expires_at = ? WHERE uid = ?")
      .bind(pastIso, "uid_user_1")
      .run();

    const meExpired = await meEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/me", { token: "token-user-1" }),
      env
    });
    assert.equal(meExpired.status, 200);
    const meExpiredBody = await meExpired.json();
    assert.equal(meExpiredBody.membership.effectiveStatus, "expired");
    assert.equal(meExpiredBody.membership.isPlus, false);
    assert.equal(meExpiredBody.entitlements.cloudBackupSync, false);

    const syncBlocked = await syncEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/sync", { token: "token-user-1" }),
      env
    });
    assert.equal(syncBlocked.status, 403);
  }

  // 7. Admin extends, revokes, and disables account; SQL-injection-like filters stay safe
  {
    const extRes = await adminManageEndpoint.onRequestPost({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships/manage", {
        method: "POST",
        token: "token-admin",
        body: { uid: "uid_user_1", action: "extend", planCode: "yearly", durationDays: 365, reason: "تمديد سنوي" }
      }),
      env
    });
    assert.equal(extRes.status, 200);
    assert.equal((await extRes.json()).membership.isPlus, true);

    const revRes = await adminManageEndpoint.onRequestPost({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships/manage", {
        method: "POST",
        token: "token-admin",
        body: { uid: "uid_user_1", action: "revoke", reason: "إلغاء تجريبي" }
      }),
      env
    });
    assert.equal(revRes.status, 200);
    assert.equal((await revRes.json()).membership.effectiveStatus, "revoked");

    const disRes = await adminManageEndpoint.onRequestPost({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships/manage", {
        method: "POST",
        token: "token-admin",
        body: { uid: "uid_user_1", action: "account_disabled", reason: "مخالفة شروط الاستخدام" }
      }),
      env
    });
    assert.equal(disRes.status, 200);

    const meDisabled = await meEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/me", { token: "token-user-1" }),
      env
    });
    assert.equal(meDisabled.status, 403);
    assert.equal((await meDisabled.json()).code, "ACCOUNT_DISABLED");

    const sqliRes = await adminMembershipsEndpoint.onRequestGet({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/memberships?q=';DROP TABLE memberships;--", { token: "token-admin" }),
      env
    });
    assert.equal(sqliRes.status, 200);
    const sqliJson = await sqliRes.json();
    assert.equal(sqliJson.summary.totalUsers >= 1, true);
  }

  // 8. Admin plan editor updates plan & preserves constraints
  {
    const patchPlan = await adminPlansEndpoint.onRequestPatch({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/plans", {
        method: "PATCH",
        token: "token-admin",
        body: { code: "monthly", priceCents: 399, currency: "USD" }
      }),
      env
    });
    assert.equal(patchPlan.status, 200);
    const patched = await patchPlan.json();
    assert.equal(patched.plan.priceCents, 399);

    const invalidFreePrice = await adminPlansEndpoint.onRequestPatch({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/plans", {
        method: "PATCH",
        token: "token-admin",
        body: { code: "free", priceCents: 199 }
      }),
      env
    });
    assert.equal(invalidFreePrice.status, 400);
  }

  // 9. Payment checkout rejects card PAN fields (400) & blocks checkout cleanly while disabled (503) without granting PLUS
  {
    const panRes = await checkoutEndpoint.onRequestPost({
      request: req("https://noor-alabad.pages.dev/api/payments/checkout", {
        method: "POST",
        token: "token-user-2",
        body: { planCode: "monthly", cardNumber: "4111111111111111" }
      }),
      env
    });
    assert.equal(panRes.status, 400);
    assert.equal((await panRes.json()).code, "CARD_DATA_PROHIBITED");

    const blockedRes = await checkoutEndpoint.onRequestPost({
      request: req("https://noor-alabad.pages.dev/api/payments/checkout", {
        method: "POST",
        token: "token-user-2",
        body: { planCode: "yearly" }
      }),
      env
    });
    assert.equal(blockedRes.status, 503);
    assert.equal((await blockedRes.json()).code, "PAYMENT_DISABLED");

    const meUser2 = await meEndpoint.onRequestGet({
      request: req("https://noor-alabad.pages.dev/api/membership/me", { token: "token-user-2" }),
      env
    });
    assert.equal((await meUser2.json()).membership.isPlus, false);

    const webhookRes = await webhookEndpoint.onRequestPost({
      request: req("https://noor-alabad.pages.dev/api/payments/webhook", {
        method: "POST",
        body: { event: "payment.succeeded" }
      }),
      env
    });
    assert.equal(webhookRes.status, 503);
    assert.equal((await webhookRes.json()).code, "PAYMENT_DISABLED");

    const auditRes = await adminAuditEndpoint.onRequestGet({
      request: req("https://noor-alabad-admin.pages.dev/api/admin/audit-logs", { token: "token-admin" }),
      env
    });
    assert.equal(auditRes.status, 200);
    const auditBody = await auditRes.json();
    assert.ok(auditBody.auditLogs.some(l => l.action === "grant"));
    assert.ok(auditBody.auditLogs.some(l => l.action === "expire_sync"));
    assert.ok(auditBody.auditLogs.some(l => l.action === "revoke"));
    assert.ok(auditBody.auditLogs.some(l => l.action === "account_disabled"));
    assert.ok(auditBody.auditLogs.some(l => l.action === "payment_blocked"));
    assert.ok(auditBody.paymentTransactions.some(t => t.status === "disabled_rejected"));
  }
});
