import { publicJsonResponse, publicOptionsResponse } from "../../_lib/admin.js";
import { buildPaymentMethods } from "../../_lib/paymentMethods.js";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  return publicJsonResponse(request, { methods: buildPaymentMethods(env), serverTime: new Date().toISOString() }, 200, "GET, OPTIONS");
}
