import { jsonResponse, verifyFirebaseRequest } from "../../_lib/firebase-auth.js";

const PAGE_SIZE = 25;
const ISO_TIMESTAMP = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,3})?Z$/;

function badRequest(message) {
  return jsonResponse({ error: message }, 400);
}

export async function onRequestGet({ request, env }) {
  if (!env.SITE_DB) {
    return jsonResponse({ error: "Membership service is not configured" }, 503);
  }

  const identity = await verifyFirebaseRequest(request, env.FIREBASE_PROJECT_ID);
  if (identity.response) return identity.response;

  const url = new URL(request.url);
  const before = url.searchParams.get("before");
  const beforeId = url.searchParams.get("beforeId");

  if ((before && !beforeId) || (!before && beforeId)) {
    return badRequest("Both before and beforeId are required for pagination");
  }

  if (before && (!ISO_TIMESTAMP.test(before) || Number.isNaN(Date.parse(before)))) {
    return badRequest("Invalid pagination timestamp");
  }

  if (beforeId && (beforeId.length > 128 || !/^[a-zA-Z0-9_-]+$/.test(beforeId))) {
    return badRequest("Invalid pagination cursor");
  }

  try {
    const statement = before
      ? env.SITE_DB.prepare(
          `SELECT id, plan_code, provider, amount_minor, currency, status, created_at, paid_at
           FROM membership_orders
           WHERE user_uid = ?
             AND (created_at < ? OR (created_at = ? AND id < ?))
           ORDER BY created_at DESC, id DESC
           LIMIT ?`
        ).bind(identity.uid, before, before, beforeId, PAGE_SIZE + 1)
      : env.SITE_DB.prepare(
          `SELECT id, plan_code, provider, amount_minor, currency, status, created_at, paid_at
           FROM membership_orders
           WHERE user_uid = ?
           ORDER BY created_at DESC, id DESC
           LIMIT ?`
        ).bind(identity.uid, PAGE_SIZE + 1);

    const result = await statement.all();
    const rows = Array.isArray(result.results) ? result.results : [];
    const hasMore = rows.length > PAGE_SIZE;
    const page = rows.slice(0, PAGE_SIZE);
    const last = page[page.length - 1];

    return jsonResponse({
      orders: page.map((row) => ({
        id: row.id,
        plan: row.plan_code,
        provider: row.provider,
        amountMinor: row.amount_minor,
        currency: row.currency,
        status: row.status,
        createdAt: row.created_at,
        paidAt: row.paid_at
      })),
      nextCursor: hasMore && last
        ? { before: last.created_at, beforeId: last.id }
        : null
    });
  } catch {
    return jsonResponse({ error: "Unable to read purchase history" }, 503);
  }
}
