import { jsonResponse, optionsResponse, verifyAdmin } from "../../../_lib/admin.js";
import { applyAdminMembershipAction } from "../../../_lib/membership.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "POST, OPTIONS");
}

export async function onRequestPost({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) {
    return jsonResponse(request, { error: "غير مخوّل لتعديل العضويات." }, admin.status, "POST, OPTIONS");
  }
  if (!env.SITE_DB) {
    return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "POST, OPTIONS");
  }

  let payload;
  try {
    payload = await request.json();
  } catch (_) {
    return jsonResponse(request, { error: "تعذر قراءة بيانات العملية." }, 400, "POST, OPTIONS");
  }

  try {
    const result = await applyAdminMembershipAction(
      env.SITE_DB,
      {
        adminUid: admin.uid,
        targetUid: String(payload?.uid || "").trim(),
        action: String(payload?.action || "").trim(),
        planCode: payload?.planCode ? String(payload.planCode).trim() : undefined,
        durationDays: payload?.durationDays,
        expiresAt: payload?.expiresAt ? String(payload.expiresAt).trim() : undefined,
        reason: payload?.reason
      },
      new Date()
    );

    if (!result.ok) {
      return jsonResponse(request, { error: result.error }, result.status, "POST, OPTIONS");
    }

    return jsonResponse(
      request,
      {
        ok: true,
        user: {
          uid: result.userRow.uid,
          email: result.userRow.email,
          displayName: result.userRow.display_name,
          accountStatus: result.userRow.account_status
        },
        membership: result.effective
      },
      200,
      "POST, OPTIONS"
    );
  } catch (error) {
    console.error("Admin membership mutation failed.", error);
    return jsonResponse(request, { error: "تعذر تنفيذ العملية الإدارية." }, 503, "POST, OPTIONS");
  }
}
