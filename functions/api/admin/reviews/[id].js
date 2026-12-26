import {jsonResponse,optionsResponse,verifyAdmin} from "../../../_lib/admin.js";

export function onRequestOptions({request}) {
  return optionsResponse(request);
}

export async function onRequestPatch({request,env,params}) {
  const admin = await verifyAdmin(request);
  if (!admin.ok) return jsonResponse(request,{error:"غير مخوّل لإدارة التقييمات."},admin.status);
  if (!env.SITE_DB) return jsonResponse(request,{error:"قاعدة بيانات الموقع غير متاحة."},503);

  const id = String(params?.id || "");
  if (!/^[0-9a-f-]{36}$/i.test(id)) return jsonResponse(request,{error:"معرّف التقييم غير صحيح."},400);
  let payload;
  try {
    payload = await request.json();
  } catch (_) {
    return jsonResponse(request,{error:"الطلب غير صالح."},400);
  }
  const status = payload.status;
  if (status !== "approved" && status !== "rejected") {
    return jsonResponse(request,{error:"اختر اعتماد التقييم أو رفضه."},400);
  }

  try {
    const result = await env.SITE_DB.prepare(
      "UPDATE sakina_site_reviews SET status = ?, moderated_at = ?, moderated_by = ? WHERE id = ?"
    ).bind(status,new Date().toISOString(),admin.uid,id).run();
    if (!result.meta?.changes) return jsonResponse(request,{error:"لم يتم العثور على التقييم."},404);
    return jsonResponse(request,{ok:true,status});
  } catch (error) {
    console.error("Review moderation failed.",error);
    return jsonResponse(request,{error:"تعذر تحديث حالة التقييم."},503);
  }
}
