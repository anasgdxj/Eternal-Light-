import { jsonResponse, optionsResponse, verifyAdmin } from "../../_lib/admin.js";
import { formatPlanRow, VALID_PLANS, writeAuditLog } from "../../_lib/membership.js";

export function onRequestOptions({ request }) {
  return optionsResponse(request, "GET, PATCH, OPTIONS");
}

export async function onRequestGet({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) {
    return jsonResponse(request, { error: "غير مخوّل لإدارة الخطط." }, admin.status, "GET, PATCH, OPTIONS");
  }
  if (!env.SITE_DB) {
    return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "GET, PATCH, OPTIONS");
  }

  try {
    const res = await env.SITE_DB
      .prepare("SELECT * FROM membership_plans ORDER BY sort_order ASC")
      .all();
    return jsonResponse(
      request,
      { plans: (res.results || []).map(formatPlanRow) },
      200,
      "GET, PATCH, OPTIONS"
    );
  } catch (error) {
    console.error("Admin plans list failed.", error);
    return jsonResponse(request, { error: "تعذر تحميل الخطط." }, 503, "GET, PATCH, OPTIONS");
  }
}

export async function onRequestPatch({ request, env }) {
  const admin = await verifyAdmin(request, env);
  if (!admin.ok) {
    return jsonResponse(request, { error: "غير مخوّل لتعديل الخطط." }, admin.status, "GET, PATCH, OPTIONS");
  }
  if (!env.SITE_DB) {
    return jsonResponse(request, { error: "قاعدة بيانات الموقع غير متاحة." }, 503, "GET, PATCH, OPTIONS");
  }

  let payload;
  try {
    payload = await request.json();
  } catch (_) {
    return jsonResponse(request, { error: "صيغة الطلب غير صالحة." }, 400, "GET, PATCH, OPTIONS");
  }

  const code = String(payload?.code || "").trim();
  if (!VALID_PLANS.includes(code)) {
    return jsonResponse(request, { error: "رمز الخطة غير صالح." }, 400, "GET, PATCH, OPTIONS");
  }

  try {
    const existing = await env.SITE_DB
      .prepare("SELECT * FROM membership_plans WHERE code = ?")
      .bind(code)
      .first();
    if (!existing) {
      return jsonResponse(request, { error: "الخطة غير موجودة." }, 404, "GET, PATCH, OPTIONS");
    }

    const priceCents = payload.priceCents !== undefined
      ? Math.max(0, Math.min(1000000, Math.round(Number(payload.priceCents))))
      : Number(existing.price_cents);
    if (!Number.isFinite(priceCents) || (code === "free" && priceCents !== 0)) {
      return jsonResponse(request, { error: "قيمة السعر غير صالحة." }, 400, "GET, PATCH, OPTIONS");
    }

    const currency = payload.currency !== undefined
      ? String(payload.currency).trim().toUpperCase().slice(0, 3)
      : existing.currency;
    if (!/^[A-Z]{3}$/.test(currency)) {
      return jsonResponse(request, { error: "رمز العملة يجب أن يتكون من 3 أحرف (مثل USD أو TRY)." }, 400, "GET, PATCH, OPTIONS");
    }

    const nameAr = payload.nameAr !== undefined ? String(payload.nameAr).trim().slice(0, 80) : existing.name_ar;
    const nameEn = payload.nameEn !== undefined ? String(payload.nameEn).trim().slice(0, 80) : existing.name_en;
    const descAr = payload.descriptionAr !== undefined ? String(payload.descriptionAr).trim().slice(0, 240) : existing.description_ar;
    const descEn = payload.descriptionEn !== undefined ? String(payload.descriptionEn).trim().slice(0, 240) : existing.description_en;
    const badgeAr = payload.badgeAr !== undefined ? String(payload.badgeAr || "").trim().slice(0, 40) : existing.badge_ar;
    const badgeEn = payload.badgeEn !== undefined ? String(payload.badgeEn || "").trim().slice(0, 40) : existing.badge_en;
    const isActive = payload.isActive !== undefined ? (payload.isActive ? 1 : 0) : existing.is_active;

    let durationDays = existing.duration_days;
    if (code === "monthly" || code === "yearly") {
      if (payload.durationDays !== undefined) {
        const d = Number(payload.durationDays);
        if (!Number.isInteger(d) || d < 1 || d > 3650) {
          return jsonResponse(request, { error: "المدة بالأيام غير صالحة." }, 400, "GET, PATCH, OPTIONS");
        }
        durationDays = d;
      }
    }

    let featuresJson = existing.features_json;
    if (Array.isArray(payload.features)) {
      const cleaned = payload.features
        .filter(f => f && typeof f.key === "string" && typeof f.titleAr === "string")
        .slice(0, 20)
        .map(f => ({
          key: String(f.key).trim().slice(0, 48),
          titleAr: String(f.titleAr).trim().slice(0, 140),
          titleEn: String(f.titleEn || f.titleAr).trim().slice(0, 140),
          freeIncluded: Boolean(f.freeIncluded),
          plusIncluded: Boolean(f.plusIncluded)
        }));
      featuresJson = JSON.stringify(cleaned);
    }

    const updatedAt = new Date().toISOString();
    await env.SITE_DB
      .prepare(
        `UPDATE membership_plans
         SET name_ar = ?, name_en = ?, description_ar = ?, description_en = ?,
             duration_days = ?, price_cents = ?, currency = ?,
             badge_ar = ?, badge_en = ?, features_json = ?,
             is_active = ?, updated_at = ?, updated_by = ?
         WHERE code = ?`
      )
      .bind(
        nameAr || existing.name_ar,
        nameEn || existing.name_en,
        descAr || existing.description_ar,
        descEn || existing.description_en,
        durationDays,
        priceCents,
        currency,
        badgeAr || null,
        badgeEn || null,
        featuresJson,
        isActive,
        updatedAt,
        admin.uid,
        code
      )
      .run();

    await writeAuditLog(env.SITE_DB, {
      targetUid: `plan:${code}`,
      actorUid: admin.uid,
      actorRole: "admin",
      action: "plan_updated",
      previousPlan: code,
      newPlan: code,
      reason: `Updated plan pricing/features (${priceCents} ${currency}, active=${isActive})`,
      createdAt: updatedAt
    });

    const updatedRow = await env.SITE_DB
      .prepare("SELECT * FROM membership_plans WHERE code = ?")
      .bind(code)
      .first();

    return jsonResponse(
      request,
      { ok: true, plan: formatPlanRow(updatedRow) },
      200,
      "GET, PATCH, OPTIONS"
    );
  } catch (error) {
    console.error("Admin plan update failed.", error);
    return jsonResponse(request, { error: "تعذر تحديث إعدادات الخطة." }, 503, "GET, PATCH, OPTIONS");
  }
}
