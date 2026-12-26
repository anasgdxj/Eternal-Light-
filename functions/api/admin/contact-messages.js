import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) return jsonResponse(request, { error: "غير مخوّل لعرض الرسائل." }, admin.status, "GET, OPTIONS");
  if (!env.SITE_DB) return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "GET, OPTIONS");

  const url = new URL(request.url);
  const status = String(url.searchParams.get("status") || "NEW").toUpperCase();
  const limit = Math.max(10, Math.min(100, Number(url.searchParams.get("limit")) || 50));
  if (!["NEW", "READ", "RESOLVED", "ALL"].includes(status)) {
    return jsonResponse(request, { error: "حالة الرسائل غير صالحة." }, 400, "GET, OPTIONS");
  }

  try {
    const where = status === "ALL" ? "" : "WHERE status = ?";
    const query = env.SITE_DB.prepare(
      `SELECT id, name, email, subject, message, created_at, status
       FROM sakina_site_contact_messages ${where}
       ORDER BY created_at DESC
       LIMIT ?`
    );
    const result = status === "ALL" ? await query.bind(limit).all() : await query.bind(status, limit).all();
    const counts = await env.SITE_DB.prepare(
      "SELECT SUM(CASE WHEN status = 'NEW' THEN 1 ELSE 0 END) AS new_count, COUNT(*) AS total_count FROM sakina_site_contact_messages"
    ).first();

    return jsonResponse(request, {
      messages: result.results || [],
      summary: { newCount: Number(counts?.new_count || 0), totalCount: Number(counts?.total_count || 0) },
      serverTime: new Date().toISOString()
    }, 200, "GET, OPTIONS");
  } catch (error) {
    console.error("Admin contact messages query failed.", error);
    return jsonResponse(request, { error: "تعذر تحميل رسائل التواصل." }, 503, "GET, OPTIONS");
  }
}
