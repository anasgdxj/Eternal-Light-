import {
  publicJsonResponse,
  publicOptionsResponse,
  verifyFirebaseUser
} from "../../_lib/admin.js";
import { syncAndReadMembership } from "../../_lib/membership.js";

const MAX_SYNC_BYTES = 65536;

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "GET, PUT, OPTIONS");
}

function sanitizeSyncPayload(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) return null;
  const surahId = Math.max(1, Math.min(114, Number(input.lastReadSurahId) || 1));
  const ayahNum = Math.max(1, Number(input.lastReadAyahNumber) || 1);
  const khatmahTargetDays = Math.max(7, Math.min(90, Number(input.khatmahTargetDays) || 30));
  const dhikrLifetimeCount = Math.max(0, Number(input.dhikrLifetimeCount) || 0);

  const completedKhatmahJuz = Array.isArray(input.completedKhatmahJuz)
    ? [...new Set(input.completedKhatmahJuz.map(Number).filter(n => Number.isInteger(n) && n >= 1 && n <= 30))]
    : [];

  const favoriteSurahIds = Array.isArray(input.favoriteSurahIds)
    ? [...new Set(input.favoriteSurahIds.map(Number).filter(n => Number.isInteger(n) && n >= 1 && n <= 114))]
    : [];

  const favoriteAsmaIds = Array.isArray(input.favoriteAsmaIds)
    ? [...new Set(input.favoriteAsmaIds.map(Number).filter(n => Number.isInteger(n) && n >= 1 && n <= 99))]
    : [];

  const bookmarkedAyahKeys = Array.isArray(input.bookmarkedAyahKeys)
    ? [...new Set(
        input.bookmarkedAyahKeys
          .map(v => String(v || "").trim())
          .filter(v => /^\d{1,3}:\d{1,3}$/.test(v))
      )].slice(0, 500)
    : [];

  return {
    lastReadSurahId: surahId,
    lastReadAyahNumber: ayahNum,
    khatmahTargetDays,
    completedKhatmahJuz,
    favoriteSurahIds,
    favoriteAsmaIds,
    bookmarkedAyahKeys,
    dhikrLifetimeCount,
    clientUpdatedAt: typeof input.clientUpdatedAt === "string"
      ? input.clientUpdatedAt.slice(0, 40)
      : new Date().toISOString()
  };
}

export async function onRequestGet({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { error: "خدمة المزامنة غير متاحة." }, 503, "GET, PUT, OPTIONS");
  }

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) {
    return publicJsonResponse(request, { error: auth.error || "غير مصرح." }, auth.status, "GET, PUT, OPTIONS");
  }

  try {
    const { userRow, effective } = await syncAndReadMembership(env.SITE_DB, auth, new Date());
    if (userRow?.account_status === "disabled") {
      return publicJsonResponse(request, { error: "الحساب معطّل.", code: "ACCOUNT_DISABLED" }, 403, "GET, PUT, OPTIONS");
    }
    if (!effective.isPlus) {
      return publicJsonResponse(
        request,
        { error: "المزامنة السحابية ميزة مخصصة لأعضاء ANASQOR PLUS.", code: "PLUS_REQUIRED" },
        403,
        "GET, PUT, OPTIONS"
      );
    }

    const row = await env.SITE_DB
      .prepare("SELECT schema_version, payload_json, updated_at FROM user_cloud_sync WHERE uid = ?")
      .bind(auth.uid)
      .first();

    let snapshot = null;
    if (row?.payload_json) {
      try { snapshot = JSON.parse(row.payload_json); } catch (_) { snapshot = null; }
    }

    return publicJsonResponse(
      request,
      {
        hasSnapshot: Boolean(snapshot),
        schemaVersion: row?.schema_version || 1,
        updatedAt: row?.updated_at || null,
        snapshot
      },
      200,
      "GET, PUT, OPTIONS"
    );
  } catch (error) {
    console.error("Cloud sync read failed.", error);
    return publicJsonResponse(request, { error: "تعذر قراءة بيانات المزامنة." }, 503, "GET, PUT, OPTIONS");
  }
}

export async function onRequestPut({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { error: "خدمة المزامنة غير متاحة." }, 503, "GET, PUT, OPTIONS");
  }

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) {
    return publicJsonResponse(request, { error: auth.error || "غير مصرح." }, auth.status, "GET, PUT, OPTIONS");
  }

  const contentType = request.headers.get("content-type") || "";
  if (!contentType.includes("application/json")) {
    return publicJsonResponse(request, { error: "نوع الطلب غير مدعوم." }, 415, "GET, PUT, OPTIONS");
  }

  try {
    const { userRow, effective } = await syncAndReadMembership(env.SITE_DB, auth, new Date());
    if (userRow?.account_status === "disabled") {
      return publicJsonResponse(request, { error: "الحساب معطّل.", code: "ACCOUNT_DISABLED" }, 403, "GET, PUT, OPTIONS");
    }
    if (!effective.isPlus) {
      return publicJsonResponse(
        request,
        { error: "المزامنة السحابية ميزة مخصصة لأعضاء ANASQOR PLUS.", code: "PLUS_REQUIRED" },
        403,
        "GET, PUT, OPTIONS"
      );
    }

    const rawText = await request.text();
    if (rawText.length > MAX_SYNC_BYTES) {
      return publicJsonResponse(request, { error: "حجم بيانات المزامنة يتجاوز الحد المسموح." }, 413, "GET, PUT, OPTIONS");
    }

    let parsed;
    try { parsed = JSON.parse(rawText); } catch (_) { parsed = null; }
    const clean = sanitizeSyncPayload(parsed);
    if (!clean) {
      return publicJsonResponse(request, { error: "صيغة بيانات المزامنة غير صالحة." }, 400, "GET, PUT, OPTIONS");
    }

    const updatedAt = new Date().toISOString();
    await env.SITE_DB
      .prepare(
        `INSERT INTO user_cloud_sync (uid, schema_version, payload_json, updated_at)
         VALUES (?, 1, ?, ?)
         ON CONFLICT(uid) DO UPDATE SET
           schema_version = excluded.schema_version,
           payload_json = excluded.payload_json,
           updated_at = excluded.updated_at`
      )
      .bind(auth.uid, JSON.stringify(clean), updatedAt)
      .run();

    return publicJsonResponse(
      request,
      { ok: true, updatedAt, snapshot: clean },
      200,
      "GET, PUT, OPTIONS"
    );
  } catch (error) {
    console.error("Cloud sync write failed.", error);
    return publicJsonResponse(request, { error: "تعذر حفظ بيانات المزامنة." }, 503, "GET, PUT, OPTIONS");
  }
}
