import { jsonResponse, verifyFirebaseRequest } from "../../_lib/firebase-auth.js";

const FREE_ENTITLEMENT = {
  plan: "free",
  status: "inactive",
  features: [],
  startsAt: null,
  expiresAt: null
};

export async function onRequestGet({ request, env }) {
  if (!env.SITE_DB) {
    return jsonResponse({ error: "Membership service is not configured" }, 503);
  }

  const identity = await verifyFirebaseRequest(request, env.FIREBASE_PROJECT_ID);
  if (identity.response) return identity.response;

  const now = Date.now();

  try {
    const row = await env.SITE_DB
      .prepare(
        `SELECT plan_code, status, starts_at, expires_at
         FROM membership_entitlements
         WHERE user_uid = ?
         LIMIT 1`
      )
      .bind(identity.uid)
      .first();

    if (!row) return jsonResponse(FREE_ENTITLEMENT);

    const startsAt = typeof row.starts_at === "string" ? Date.parse(row.starts_at) : Number.NaN;
    const expiresAt = typeof row.expires_at === "string" ? Date.parse(row.expires_at) : Number.NaN;
    const startsAtValid = Number.isFinite(startsAt) && startsAt <= now;
    const planValid = ["plus_monthly", "plus_yearly", "plus_lifetime"].includes(row.plan_code);
    const expiryValid = row.plan_code === "plus_lifetime"
      ? row.expires_at === null
      : Number.isFinite(expiresAt) && expiresAt > now;
    const statusValid = row.status === "active";

    if (!startsAtValid || !expiryValid || !statusValid || !planValid) {
      return jsonResponse(FREE_ENTITLEMENT);
    }

    return jsonResponse({
      plan: row.plan_code,
      status: row.status,
      features: [
        "advanced_customization",
        "expanded_audio_library",
        "advanced_reading_insights",
        "cross_device_sync"
      ],
      startsAt: row.starts_at,
      expiresAt: row.expires_at
    });
  } catch {
    return jsonResponse({ error: "Unable to read membership status" }, 503);
  }
}
