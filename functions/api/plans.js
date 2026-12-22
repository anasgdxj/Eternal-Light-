import { publicJsonResponse, publicOptionsResponse } from "../_lib/admin.js";
import { formatPlanRow, resolveEntitlements } from "../_lib/membership.js";
import { resolvePaymentGatewayState } from "../_lib/payments.js";
import { buildPaymentMethods } from "../_lib/paymentMethods.js";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { error: "Membership catalog unavailable." }, 503, "GET, OPTIONS");
  }

  try {
    const result = await env.SITE_DB
      .prepare("SELECT * FROM membership_plans WHERE is_active = 1 ORDER BY sort_order ASC")
      .all();

    const plans = (result.results || []).map(formatPlanRow);
    const paymentGateway = await resolvePaymentGatewayState(env, env.SITE_DB);

    return publicJsonResponse(
      request,
      {
        plans,
        freeEntitlements: resolveEntitlements(false),
        plusEntitlements: resolveEntitlements(true),
        paymentGateway,
        paymentMethods: buildPaymentMethods(env),
        serverTime: new Date().toISOString()
      },
      200,
      "GET, OPTIONS"
    );
  } catch (error) {
    console.error("Failed to load membership plans.", error);
    return publicJsonResponse(request, { error: "Membership catalog unavailable." }, 503, "GET, OPTIONS");
  }
}
