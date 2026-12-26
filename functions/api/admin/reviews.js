import {jsonResponse,optionsResponse,verifyAdmin} from "../../_lib/admin.js";

export function onRequestOptions({request}) {
  return optionsResponse(request);
}

export async function onRequestGet({request,env}) {
  const admin = await verifyAdmin(request);
  if (!admin.ok) return jsonResponse(request,{error:"غير مخوّل لإدارة التقييمات."},admin.status);
  if (!env.SITE_DB) return jsonResponse(request,{error:"قاعدة بيانات الموقع غير متاحة."},503);

  const requestedStatus = new URL(request.url).searchParams.get("status") || "pending";
  const allowed = ["pending","approved","rejected"];
  const status = allowed.includes(requestedStatus) ? requestedStatus : "pending";
  try {
    const result = await env.SITE_DB.prepare(
      "SELECT id,display_name,rating,comment,status,created_at FROM sakina_site_reviews WHERE status = ? ORDER BY created_at DESC LIMIT 100"
    ).bind(status).all();
    return jsonResponse(request,{reviews:result.results || []});
  } catch (error) {
    console.error("Admin review list failed.",error);
    return jsonResponse(request,{error:"تعذر تحميل التقييمات."},503);
  }
}
