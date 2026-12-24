export const VALID_PLANS = ["free", "monthly", "yearly", "lifetime"];
export const PAID_PLANS = ["monthly", "yearly", "lifetime"];
export const FREE_CUSTOM_REMINDER_LIMIT = 0;
export const FREE_FLOATING_STYLE_LIMIT = 0;

const PLAN_DEFAULT_DURATIONS = {
  free: null,
  monthly: 30,
  yearly: 365,
  lifetime: null
};

export function resolveEntitlements(isPlus) {
  const plus = Boolean(isPlus);
  return {
    // Core religious features remain free forever.
    coreQuran: true,
    coreTafsir: true,
    coreAdhkar: true,
    corePrayerTimes: true,
    coreQibla: true,
    coreTasbih: true,
    coreHijriCalendar: true,
    coreAsmaAllah: true,
    coreHadithLibrary: true,

    // Cloud sync is already available to signed-in users in the current app.
    cloudBackupSync: true,

    // Only the advanced 30-day analytics are currently implemented as a Plus gate.
    premiumTypographyAndIcons: false,
    allFloatingOverlayStyles: false,
    unlimitedCustomReminders: false,
    extendedKhatmahAnalytics: plus,
    plusSupporterBadge: false,

    // These capabilities are not shipped yet, so no plan advertises numeric quotas.
    maxCustomReminders: FREE_CUSTOM_REMINDER_LIMIT,
    maxFloatingOverlayStyles: FREE_FLOATING_STYLE_LIMIT
  };
}

export function parseFeaturesJson(raw) {
  try {
    const parsed = JSON.parse(raw || "[]");
    return Array.isArray(parsed) ? parsed : [];
  } catch (_) {
    return [];
  }
}

export function formatPlanRow(row) {
  return {
    code: row.code,
    nameAr: row.name_ar,
    nameEn: row.name_en,
    descriptionAr: row.description_ar,
    descriptionEn: row.description_en,
    billingCycle: row.billing_cycle,
    durationDays: row.duration_days == null ? null : Number(row.duration_days),
    priceCents: Number(row.price_cents || 0),
    currency: String(row.currency || "USD"),
    badgeAr: row.badge_ar || null,
    badgeEn: row.badge_en || null,
    features: parseFeaturesJson(row.features_json),
    isActive: Number(row.is_active) === 1,
    sortOrder: Number(row.sort_order || 0),
    updatedAt: row.updated_at
  };
}

export function computeEffectiveMembership(userRow, membershipRow, nowDate = new Date()) {
  const nowMs = nowDate.getTime();
  const accountStatus = userRow?.account_status === "disabled" ? "disabled" : "active";
  const rawPlan = VALID_PLANS.includes(membershipRow?.plan_code) ? membershipRow.plan_code : "free";
  const rawStatus = membershipRow?.status || "free";
  const startedAt = membershipRow?.started_at || null;
  const expiresAt = membershipRow?.expires_at || null;
  const revokedAt = membershipRow?.revoked_at || null;
  const revokedReason = membershipRow?.revoked_reason || null;

  if (accountStatus === "disabled") {
    return {
      planCode: rawPlan,
      storedStatus: rawStatus,
      effectiveStatus: "disabled",
      isPlus: false,
      needsExpireSync: false,
      startedAt,
      expiresAt,
      revokedAt,
      revokedReason,
      remainingDays: 0,
      source: membershipRow?.source || "system"
    };
  }

  if (rawStatus === "revoked") {
    return {
      planCode: rawPlan,
      storedStatus: rawStatus,
      effectiveStatus: "revoked",
      isPlus: false,
      needsExpireSync: false,
      startedAt,
      expiresAt,
      revokedAt,
      revokedReason,
      remainingDays: 0,
      source: membershipRow?.source || "system"
    };
  }

  if (rawPlan === "free" || rawStatus === "free") {
    return {
      planCode: "free",
      storedStatus: rawStatus,
      effectiveStatus: "free",
      isPlus: false,
      needsExpireSync: false,
      startedAt,
      expiresAt: null,
      revokedAt,
      revokedReason,
      remainingDays: null,
      source: membershipRow?.source || "system"
    };
  }

  if (rawPlan === "lifetime") {
    const active = rawStatus === "active";
    return {
      planCode: "lifetime",
      storedStatus: rawStatus,
      effectiveStatus: active ? "active" : rawStatus,
      isPlus: active,
      needsExpireSync: false,
      startedAt,
      expiresAt: null,
      revokedAt,
      revokedReason,
      remainingDays: null,
      source: membershipRow?.source || "system"
    };
  }

  // Monthly or Yearly time-bound plan
  const expiresMs = expiresAt ? Date.parse(expiresAt) : NaN;
  if (rawStatus === "expired" || !Number.isFinite(expiresMs) || expiresMs <= nowMs) {
    return {
      planCode: rawPlan,
      storedStatus: rawStatus,
      effectiveStatus: "expired",
      isPlus: false,
      needsExpireSync: rawStatus === "active",
      startedAt,
      expiresAt,
      revokedAt,
      revokedReason,
      remainingDays: 0,
      source: membershipRow?.source || "system"
    };
  }

  if (rawStatus !== "active") {
    return {
      planCode: rawPlan,
      storedStatus: rawStatus,
      effectiveStatus: rawStatus,
      isPlus: false,
      needsExpireSync: false,
      startedAt,
      expiresAt,
      revokedAt,
      revokedReason,
      remainingDays: 0,
      source: membershipRow?.source || "system"
    };
  }

  const remainingDays = Math.max(1, Math.ceil((expiresMs - nowMs) / 86400000));
  return {
    planCode: rawPlan,
    storedStatus: rawStatus,
    effectiveStatus: "active",
    isPlus: true,
    needsExpireSync: false,
    startedAt,
    expiresAt,
    revokedAt,
    revokedReason,
    remainingDays,
    source: membershipRow?.source || "system"
  };
}

export async function writeAuditLog(db, entry) {
  const id = crypto.randomUUID();
  const createdAt = entry.createdAt || new Date().toISOString();
  await db
    .prepare(
      `INSERT INTO membership_audit_logs (
        id, target_uid, actor_uid, actor_role, action,
        previous_plan, new_plan, previous_status, new_status,
        previous_expires_at, new_expires_at, reason, metadata_json, created_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
    )
    .bind(
      id,
      entry.targetUid,
      entry.actorUid,
      entry.actorRole,
      entry.action,
      entry.previousPlan ?? null,
      entry.newPlan ?? null,
      entry.previousStatus ?? null,
      entry.newStatus ?? null,
      entry.previousExpiresAt ?? null,
      entry.newExpiresAt ?? null,
      entry.reason ?? null,
      entry.metadata ? JSON.stringify(entry.metadata) : null,
      createdAt
    )
    .run();
  return id;
}

/**
 * Ensures the Firebase authenticated user has an app_users + free memberships record.
 * Never lets any client modify role, account_status, plan_code, or status.
 */
export async function syncAndReadMembership(db, identity, nowDate = new Date()) {
  const nowIso = nowDate.toISOString();

  await db
    .prepare(
      `INSERT INTO app_users (uid, email, display_name, account_status, role, created_at, updated_at, last_seen_at)
       VALUES (?, ?, ?, 'active', 'user', ?, ?, ?)
       ON CONFLICT(uid) DO UPDATE SET
         email = COALESCE(excluded.email, app_users.email),
         display_name = COALESCE(excluded.display_name, app_users.display_name),
         updated_at = excluded.updated_at,
         last_seen_at = excluded.last_seen_at`
    )
    .bind(
      identity.uid,
      identity.email || null,
      identity.displayName || null,
      nowIso,
      nowIso,
      nowIso
    )
    .run();

  await db
    .prepare(
      `INSERT OR IGNORE INTO memberships (
        uid, plan_code, status, source, updated_at, updated_by
      ) VALUES (?, 'free', 'free', 'system', ?, 'system')`
    )
    .bind(identity.uid, nowIso)
    .run();

  const userRow = await db
    .prepare("SELECT uid, email, display_name, account_status, role, created_at, last_seen_at FROM app_users WHERE uid = ?")
    .bind(identity.uid)
    .first();

  let membershipRow = await db
    .prepare("SELECT * FROM memberships WHERE uid = ?")
    .bind(identity.uid)
    .first();

  let effective = computeEffectiveMembership(userRow, membershipRow, nowDate);

  if (effective.needsExpireSync) {
    await db
      .prepare("UPDATE memberships SET status = 'expired', updated_at = ?, updated_by = 'system' WHERE uid = ? AND status = 'active'")
      .bind(nowIso, identity.uid)
      .run();

    await writeAuditLog(db, {
      targetUid: identity.uid,
      actorUid: "system",
      actorRole: "system",
      action: "expire_sync",
      previousPlan: effective.planCode,
      newPlan: effective.planCode,
      previousStatus: "active",
      newStatus: "expired",
      previousExpiresAt: effective.expiresAt,
      newExpiresAt: effective.expiresAt,
      reason: "Automatic expiration detected on server verification",
      createdAt: nowIso
    });

    membershipRow = await db
      .prepare("SELECT * FROM memberships WHERE uid = ?")
      .bind(identity.uid)
      .first();
    effective = computeEffectiveMembership(userRow, membershipRow, nowDate);
  }

  return { userRow, membershipRow, effective };
}

export async function applyAdminMembershipAction(db, params, nowDate = new Date()) {
  const { adminUid, targetUid, action, planCode, durationDays, expiresAt, reason } = params;
  const nowIso = nowDate.toISOString();

  if (!targetUid || !/^[A-Za-z0-9:_-]{1,128}$/.test(targetUid)) {
    return { ok: false, status: 400, error: "معرّف المستخدم غير صالح." };
  }
  const cleanReason = String(reason || "").trim().slice(0, 240);
  if (cleanReason.length < 3) {
    return { ok: false, status: 400, error: "يرجى إدخال سبب واضح للعملية الإدارية (٣ أحرف على الأقل)." };
  }

  let userRow = await db
    .prepare("SELECT * FROM app_users WHERE uid = ?")
    .bind(targetUid)
    .first();

  if (!userRow) {
    return { ok: false, status: 404, error: "لم يتم العثور على هذا الحساب في قاعدة البيانات." };
  }

  await db
    .prepare(
      `INSERT OR IGNORE INTO memberships (uid, plan_code, status, source, updated_at, updated_by)
       VALUES (?, 'free', 'free', 'system', ?, 'system')`
    )
    .bind(targetUid, nowIso)
    .run();

  const currentMembership = await db
    .prepare("SELECT * FROM memberships WHERE uid = ?")
    .bind(targetUid)
    .first();

  const prevPlan = currentMembership?.plan_code || "free";
  const prevStatus = currentMembership?.status || "free";
  const prevExpiresAt = currentMembership?.expires_at || null;

  if (action === "account_disabled" || action === "account_enabled") {
    const nextAccountStatus = action === "account_disabled" ? "disabled" : "active";
    await db
      .prepare("UPDATE app_users SET account_status = ?, updated_at = ? WHERE uid = ?")
      .bind(nextAccountStatus, nowIso, targetUid)
      .run();

    await writeAuditLog(db, {
      targetUid,
      actorUid: adminUid,
      actorRole: "admin",
      action,
      previousPlan: prevPlan,
      newPlan: prevPlan,
      previousStatus: userRow.account_status,
      newStatus: nextAccountStatus,
      previousExpiresAt: prevExpiresAt,
      newExpiresAt: prevExpiresAt,
      reason: cleanReason,
      createdAt: nowIso
    });

    userRow = await db.prepare("SELECT * FROM app_users WHERE uid = ?").bind(targetUid).first();
    const effective = computeEffectiveMembership(userRow, currentMembership, nowDate);
    return { ok: true, userRow, membershipRow: currentMembership, effective };
  }

  if (action === "revoke") {
    await db
      .prepare(
        `UPDATE memberships
         SET status = 'revoked', revoked_at = ?, revoked_reason = ?, updated_at = ?, updated_by = ?, note = ?
         WHERE uid = ?`
      )
      .bind(nowIso, cleanReason, nowIso, adminUid, cleanReason, targetUid)
      .run();

    await writeAuditLog(db, {
      targetUid,
      actorUid: adminUid,
      actorRole: "admin",
      action: "revoke",
      previousPlan: prevPlan,
      newPlan: prevPlan,
      previousStatus: prevStatus,
      newStatus: "revoked",
      previousExpiresAt: prevExpiresAt,
      newExpiresAt: prevExpiresAt,
      reason: cleanReason,
      createdAt: nowIso
    });
  } else if (action === "grant") {
    if (!PAID_PLANS.includes(planCode)) {
      return { ok: false, status: 400, error: "اختر خطة صالحة للمنح (monthly أو yearly أو lifetime)." };
    }
    let nextExpiresAt = null;
    if (planCode !== "lifetime") {
      if (expiresAt) {
        const parsed = Date.parse(expiresAt);
        if (!Number.isFinite(parsed) || parsed <= nowDate.getTime()) {
          return { ok: false, status: 400, error: "تاريخ الانتهاء المحدد يجب أن يكون في المستقبل." };
        }
        nextExpiresAt = new Date(parsed).toISOString();
      } else {
        const days = Number.isInteger(Number(durationDays)) && Number(durationDays) > 0
          ? Math.min(3650, Number(durationDays))
          : PLAN_DEFAULT_DURATIONS[planCode];
        nextExpiresAt = new Date(nowDate.getTime() + days * 86400000).toISOString();
      }
    }

    await db
      .prepare(
        `UPDATE memberships
         SET plan_code = ?, status = 'active', source = 'admin_manual',
             started_at = ?, expires_at = ?, revoked_at = NULL, revoked_reason = NULL,
             updated_at = ?, updated_by = ?, note = ?
         WHERE uid = ?`
      )
      .bind(planCode, nowIso, nextExpiresAt, nowIso, adminUid, cleanReason, targetUid)
      .run();

    await writeAuditLog(db, {
      targetUid,
      actorUid: adminUid,
      actorRole: "admin",
      action: "grant",
      previousPlan: prevPlan,
      newPlan: planCode,
      previousStatus: prevStatus,
      newStatus: "active",
      previousExpiresAt: prevExpiresAt,
      newExpiresAt: nextExpiresAt,
      reason: cleanReason,
      createdAt: nowIso
    });
  } else if (action === "extend") {
    const targetPlan = PAID_PLANS.includes(planCode)
      ? planCode
      : (PAID_PLANS.includes(prevPlan) ? prevPlan : "monthly");

    if (targetPlan === "lifetime") {
      return { ok: false, status: 400, error: "العضوية الدائمة لا تحتاج إلى تمديد زمني." };
    }

    const days = Number(durationDays);
    let nextExpiresAt;
    if (expiresAt) {
      const parsed = Date.parse(expiresAt);
      if (!Number.isFinite(parsed) || parsed <= nowDate.getTime()) {
        return { ok: false, status: 400, error: "تاريخ التمديد يجب أن يكون في المستقبل." };
      }
      nextExpiresAt = new Date(parsed).toISOString();
    } else if (Number.isInteger(days) && days >= 1 && days <= 3650) {
      const prevMs = prevExpiresAt ? Date.parse(prevExpiresAt) : NaN;
      const baseMs = Number.isFinite(prevMs) && prevMs > nowDate.getTime() ? prevMs : nowDate.getTime();
      nextExpiresAt = new Date(baseMs + days * 86400000).toISOString();
    } else {
      return { ok: false, status: 400, error: "حدد عدد أيام صالح للتمديد (من ١ إلى ٣٦٥٠)." };
    }

    await db
      .prepare(
        `UPDATE memberships
         SET plan_code = ?, status = 'active', source = 'admin_manual',
             started_at = COALESCE(started_at, ?), expires_at = ?,
             revoked_at = NULL, revoked_reason = NULL,
             updated_at = ?, updated_by = ?, note = ?
         WHERE uid = ?`
      )
      .bind(targetPlan, nowIso, nextExpiresAt, nowIso, adminUid, cleanReason, targetUid)
      .run();

    await writeAuditLog(db, {
      targetUid,
      actorUid: adminUid,
      actorRole: "admin",
      action: "extend",
      previousPlan: prevPlan,
      newPlan: targetPlan,
      previousStatus: prevStatus,
      newStatus: "active",
      previousExpiresAt: prevExpiresAt,
      newExpiresAt: nextExpiresAt,
      reason: cleanReason,
      createdAt: nowIso
    });
  } else {
    return { ok: false, status: 400, error: "إجراء إداري غير مدعوم." };
  }

  const updatedMembership = await db.prepare("SELECT * FROM memberships WHERE uid = ?").bind(targetUid).first();
  const effective = computeEffectiveMembership(userRow, updatedMembership, nowDate);
  return { ok: true, userRow, membershipRow: updatedMembership, effective };
}
