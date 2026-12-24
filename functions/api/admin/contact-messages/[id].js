import { jsonResponse, optionsResponse, verifyAdmin } from "../../../_lib/admin.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "PATCH, OPTIONS");
}

export async function onRequestPatch({ request, env, params }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل لتحديث الرسائل." }, admin.status, "PATCH, OPTIONS");
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "PATCH, OPTIONS");

  const id = String(params?.id || "").trim();
  if (!id || id.length > 80) return jsonResponse(request, { error: "معرّف الرسالة غير صالح." }, 400, "PATCH, OPTIONS");

  let payload;
  try {
    payload = await request.json();
  } catch {
    return jsonResponse(request, { error: "صيغة الطلب غير صحيحة." }, 400, "PATCH, OPTIONS");
  }

  const status = String(payload?.status || "").toUpperCase();
  if (!["READ", "RESOLVED"].includes(status)) {
    return jsonResponse(request, { error: "الحالة المطلوبة غير صالحة." }, 400, "PATCH, OPTIONS");
  }

  try {
    const result = await env.SITE_DB.prepare(
      "UPDATE contact_messages SET status = ?, updated_at = ?, handled_by = ? WHERE id = ?"
    ).bind(status, new Date().toISOString(), admin.uid || "admin", id).run();
    if (!result.meta?.changes) return jsonResponse(request, { error: "الرسالة غير موجودة." }, 404, "PATCH, OPTIONS");
    return jsonResponse(request, { ok: true, id, status }, 200, "PATCH, OPTIONS");
  } catch (error) {
    console.error("Admin contact message update failed.", error);
    return jsonResponse(request, { error: "تعذر تحديث الرسالة." }, 503, "PATCH, OPTIONS");
  }
}
