import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";
import { computeEffectiveMembership } from "../../_lib/membership.js";
import { resolvePaymentGatewayState } from "../../_lib/payments.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "GET, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) {
    return jsonResponse(request, { error: "غير مخوّل لإدارة العضويات." }, admin.status, "GET, OPTIONS");
  }
  if (!env.SITE_DB) {
    return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "GET, OPTIONS");
  }

  const url = new URL(request.url);
  const search = String(url.searchParams.get("q") || "").trim().toLowerCase().slice(0, 80);
  const tierFilter = String(url.searchParams.get("tier") || "all").trim();
  const statusFilter = String(url.searchParams.get("status") || "all").trim();
  const limit = Math.max(10, Math.min(200, Number(url.searchParams.get("limit")) || 100));

  try {
    const now = new Date();
    const rowsRes = await env.SITE_DB
      .prepare(
        `SELECT u.uid, u.email, u.display_name, u.account_status, u.created_at, u.last_seen_at,
                m.plan_code, m.status AS membership_status, m.source, m.started_at, m.expires_at,
                m.revoked_at, m.revoked_reason, m.updated_at, m.updated_by, m.note
         FROM app_users u
         LEFT JOIN memberships m ON m.uid = u.uid
         ORDER BY COALESCE(m.updated_at, u.updated_at) DESC
         LIMIT 500`
      )
      .all();

    const allRows = (rowsRes.results || []).map(row => {
      const effective = computeEffectiveMembership(
        { account_status: row.account_status },
        {
          plan_code: row.plan_code || "free",
          status: row.membership_status || "free",
          source: row.source || "system",
          started_at: row.started_at,
          expires_at: row.expires_at,
          revoked_at: row.revoked_at,
          revoked_reason: row.revoked_reason
        },
        now
      );

      return {
        uid: row.uid,
        email: row.email || "",
        displayName: row.display_name || "",
        accountStatus: row.account_status || "active",
        createdAt: row.created_at,
        lastSeenAt: row.last_seen_at,
        planCode: effective.planCode,
        effectiveStatus: effective.effectiveStatus,
        isPlus: effective.isPlus,
        source: effective.source,
        startedAt: effective.startedAt,
        expiresAt: effective.expiresAt,
        remainingDays: effective.remainingDays,
        revokedAt: effective.revokedAt,
        revokedReason: effective.revokedReason,
        updatedAt: row.updated_at,
        updatedBy: row.updated_by,
        note: row.note || ""
      };
    });

    const summary = {
      totalUsers: allRows.length,
      freeCount: allRows.filter(u => !u.isPlus && u.effectiveStatus === "free").length,
      paidActiveCount: allRows.filter(u => u.isPlus).length,
      monthlyCount: allRows.filter(u => u.isPlus && u.planCode === "monthly").length,
      yearlyCount: allRows.filter(u => u.isPlus && u.planCode === "yearly").length,
      lifetimeCount: allRows.filter(u => u.isPlus && u.planCode === "lifetime").length,
      expiredCount: allRows.filter(u => u.effectiveStatus === "expired").length,
      revokedCount: allRows.filter(u => u.effectiveStatus === "revoked").length,
      disabledCount: allRows.filter(u => u.effectiveStatus === "disabled").length
    };

    const filtered = allRows
      .filter(item => {
        if (tierFilter !== "all" && item.planCode !== tierFilter) return false;
        if (statusFilter !== "all" && item.effectiveStatus !== statusFilter) return false;
        if (search) {
          const hay = `${item.uid} ${item.email} ${item.displayName}`.toLowerCase();
          if (!hay.includes(search)) return false;
        }
        return true;
      })
      .slice(0, limit);

    const paymentGateway = await resolvePaymentGatewayState(env, env.SITE_DB);

    return jsonResponse(
      request,
      { summary, users: filtered, paymentGateway, serverTime: now.toISOString() },
      200,
      "GET, OPTIONS"
    );
  } catch (error) {
    console.error("Admin memberships query failed.", error);
    return jsonResponse(request, { error: "تعذر تحميل بيانات العضويات." }, 503, "GET, OPTIONS");
  }
}
