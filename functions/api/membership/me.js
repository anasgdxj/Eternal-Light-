import {
  publicJsonResponse,
  publicOptionsResponse,
  verifyFirebaseUser
} from "../../_lib/admin.js";
import { resolveEntitlements, syncAndReadMembership } from "../../_lib/membership.js";
import { resolvePaymentGatewayState } from "../../_lib/payments.js";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { error: "خدمة العضويات غير متاحة مؤقتاً." }, 503, "GET, OPTIONS");
  }

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) {
    return publicJsonResponse(request, { error: auth.error || "غير مصرح." }, auth.status, "GET, OPTIONS");
  }

  try {
    const now = new Date();
    const { userRow, effective } = await syncAndReadMembership(env.SITE_DB, auth, now);
    const paymentGateway = await resolvePaymentGatewayState(env, env.SITE_DB);

    if (userRow?.account_status === "disabled") {
      return publicJsonResponse(
        request,
        {
          error: "تم تعطيل هذا الحساب من الإدارة. تواصل مع الدعم للمراجعة.",
          code: "ACCOUNT_DISABLED",
          user: {
            uid: userRow.uid,
            email: userRow.email,
            displayName: userRow.display_name,
            accountStatus: "disabled"
          },
          membership: effective,
          entitlements: resolveEntitlements(false),
          paymentGateway,
          serverTime: now.toISOString()
        },
        403,
        "GET, OPTIONS"
      );
    }

    return publicJsonResponse(
      request,
      {
        user: {
          uid: userRow.uid,
          email: userRow.email,
          displayName: userRow.display_name,
          accountStatus: userRow.account_status,
          createdAt: userRow.created_at,
          lastSeenAt: userRow.last_seen_at
        },
        membership: effective,
        entitlements: resolveEntitlements(effective.isPlus),
        paymentGateway,
        serverTime: now.toISOString()
      },
      200,
      "GET, OPTIONS"
    );
  } catch (error) {
    console.error("Failed to fetch user membership.", error);
    return publicJsonResponse(request, { error: "تعذر التحقق من حالة العضوية." }, 503, "GET, OPTIONS");
  }
}
