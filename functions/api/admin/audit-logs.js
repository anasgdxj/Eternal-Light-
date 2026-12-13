import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";
import { resolvePaymentGatewayState } from "../../_lib/payments.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) {
    return jsonResponse(request, { error: "غير مخوّل لعرض سجل العمليات." }, admin.status, "GET, OPTIONS");
  }
  if (!env.SITE_DB) {
    return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "GET, OPTIONS");
  }

  const url = new URL(request.url);
  const uidFilter = String(url.searchParams.get("uid") || "").trim();
  const limit = Math.max(10, Math.min(200, Number(url.searchParams.get("limit")) || 60));

  try {
    const logsQuery = uidFilter
      ? env.SITE_DB
          .prepare(
            `SELECT l.*, u.email AS target_email
             FROM membership_audit_logs l
             LEFT JOIN app_users u ON u.uid = l.target_uid
             WHERE l.target_uid = ?
             ORDER BY l.created_at DESC
             LIMIT ?`
          )
          .bind(uidFilter, limit)
      : env.SITE_DB
          .prepare(
            `SELECT l.*, u.email AS target_email
             FROM membership_audit_logs l
             LEFT JOIN app_users u ON u.uid = l.target_uid
             ORDER BY l.created_at DESC
             LIMIT ?`
          )
          .bind(limit);

    const [logsRes, txRes, providersRes, gateway] = await Promise.all([
      logsQuery.all(),
      env.SITE_DB
        .prepare("SELECT * FROM payment_transactions ORDER BY created_at DESC LIMIT 40")
        .all(),
      env.SITE_DB
        .prepare("SELECT * FROM payment_providers ORDER BY is_default DESC, code ASC")
        .all(),
      resolvePaymentGatewayState(env, env.SITE_DB)
    ]);

    return jsonResponse(
      request,
      {
        auditLogs: logsRes.results || [],
        paymentTransactions: txRes.results || [],
        paymentProviders: providersRes.results || [],
        paymentGateway: gateway
      },
      200,
      "GET, OPTIONS"
    );
  } catch (error) {
    console.error("Failed to fetch admin audit logs.", error);
    return jsonResponse(request, { error: "تعذر تحميل سجل العمليات." }, 503, "GET, OPTIONS");
  }
}
