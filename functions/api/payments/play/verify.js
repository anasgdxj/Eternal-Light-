import { publicJsonResponse, publicOptionsResponse, verifyFirebaseUser } from "../../../_lib/admin.js";
import { syncAndReadMembership, PAID_PLANS } from "../../../_lib/membership.js";
import { grantMembership } from "../../../_lib/fulfillment.js";
import { playConfigured, verifyPlayPurchase } from "../../../_lib/providers/googlePlay.js";
import { sha256Hex } from "../../../_lib/codes.js";

const M = "POST, OPTIONS";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, M);
}

export async function onRequestPost({ request, env, fetchImpl }) {
  if (!env.SITE_DB) return publicJsonResponse(request, { error: "الخدمة غير متاحة." }, 503, M);
  if (!playConfigured(env)) {
    return publicJsonResponse(request, { ok: false, code: "PLAY_BILLING_DISABLED", error: "الدفع عبر Google Play غير مفعّل بعد." }, 503, M);
  }
  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, M);

  let payload = {};
  try { payload = await request.json(); } catch (_) {}
  const planCode = String(payload?.planCode || "");
  const purchaseToken = String(payload?.purchaseToken || "");
  if (!PAID_PLANS.includes(planCode) || purchaseToken.length < 20 || purchaseToken.length > 2048) {
    return publicJsonResponse(request, { ok: false, code: "INVALID_REQUEST", error: "بيانات الشراء غير صالحة." }, 400, M);
  }

  const db = env.SITE_DB;
  const now = new Date();
  const nowIso = now.toISOString();
  try {
    await syncAndReadMembership(db, auth, now);
    const tokenHash = await sha256Hex("play:" + purchaseToken);
    const owner = await db.prepare("SELECT uid FROM play_purchase_owners WHERE token_hash = ?").bind(tokenHash).first();
    if (owner && owner.uid !== auth.uid) {
      return publicJsonResponse(request, { ok: false, code: "PURCHASE_LINKED_TO_OTHER_ACCOUNT", error: "هذا الشراء مرتبط بحساب آخر." }, 409, M);
    }

    const result = await verifyPlayPurchase(env, { planCode, purchaseToken }, fetchImpl || fetch, now.getTime());
    if (!result.valid) {
      return publicJsonResponse(request, { ok: false, code: "PURCHASE_NOT_VALID", reason: result.reason, error: "تعذر التحقق من عملية الشراء." }, 402, M);
    }

    if (!owner) {
      await db.prepare("INSERT INTO play_purchase_owners (token_hash, uid, plan_code, order_id, first_seen_at, last_verified_at) VALUES (?, ?, ?, ?, ?, ?)")
        .bind(tokenHash, auth.uid, planCode, result.orderId, nowIso, nowIso).run();
    } else {
      await db.prepare("UPDATE play_purchase_owners SET last_verified_at = ?, order_id = COALESCE(?, order_id) WHERE token_hash = ?").bind(nowIso, result.orderId, tokenHash).run();
    }

    await grantMembership(db, { uid: auth.uid, planCode, source: "payment_webhook", channel: "google_play", reference: result.orderId || tokenHash.slice(0, 12), explicitExpiresAt: result.expiresAt || undefined }, now);
    const { effective } = await syncAndReadMembership(db, auth, now);
    return publicJsonResponse(request, { ok: true, acknowledge: true, membership: effective }, 200, M);
  } catch (error) {
    console.error("Play verification failed.", error);
    return publicJsonResponse(request, { error: "تعذر التحقق من الشراء حالياً." }, 503, M);
  }
}
