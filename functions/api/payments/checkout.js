import {
  publicJsonResponse,
  publicOptionsResponse,
  verifyFirebaseUser
} from "../../_lib/admin.js";
import { syncAndReadMembership } from "../../_lib/membership.js";
import {
  recordBlockedCheckoutAttempt,
  resolvePaymentGatewayState
} from "../../_lib/payments.js";

export function onRequestOptions({ request }) {
  return publicOptionsResponse(request, "POST, OPTIONS");
}

export async function onRequestPost({ request, env }) {
  if (!env.SITE_DB) {
    return publicJsonResponse(request, { error: "خدمة الدفع غير متاحة." }, 503, "POST, OPTIONS");
  }

  const auth = await verifyFirebaseUser(request, env, { disallowAnonymous: true });
  if (!auth.ok) {
    return publicJsonResponse(request, { error: auth.error || "يرجى تسجيل الدخول أولاً." }, auth.status, "POST, OPTIONS");
  }

  let payload = {};
  try {
    payload = await request.json();
  } catch (_) {
    payload = {};
  }

  // Reject any attempt to send raw card fields directly to our backend (PCI-DSS boundary).
  if (payload && (payload.cardNumber || payload.cvv || payload.pan || payload.expiryMonth)) {
    return publicJsonResponse(
      request,
      {
        ok: false,
        code: "CARD_DATA_PROHIBITED",
        error: "يُمنع إرسال بيانات البطاقة المصرفية إلى خوادم التطبيق."
      },
      400,
      "POST, OPTIONS"
    );
  }

  try {
    await syncAndReadMembership(env.SITE_DB, auth, new Date());
    const gateway = await resolvePaymentGatewayState(env, env.SITE_DB);

    if (!gateway.enabled) {
      await recordBlockedCheckoutAttempt(
        env.SITE_DB,
        auth.uid,
        payload?.planCode,
        gateway.providerCode
      );
      return publicJsonResponse(
        request,
        {
          ok: false,
          code: "PAYMENT_DISABLED",
          paymentEnabled: false,
          mode: "disabled",
          error: gateway.noticeAr,
          messageEn: gateway.noticeEn
        },
        503,
        "POST, OPTIONS"
      );
    }

    // Future provider adapter hook when officially approved & configured via secrets.
    return publicJsonResponse(
      request,
      {
        ok: false,
        code: "PROVIDER_ADAPTER_PENDING",
        paymentEnabled: false,
        error: "بوابة الدفع المحددة لم يُستكمل ربطها التشغيلي بعد."
      },
      503,
      "POST, OPTIONS"
    );
  } catch (error) {
    console.error("Checkout check failed.", error);
    return publicJsonResponse(request, { error: "تعذر معالجة طلب الدفع." }, 503, "POST, OPTIONS");
  }
}
