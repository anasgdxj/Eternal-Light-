import type {
  AdminOverviewMetrics,
  InstallationRecord,
  MemberRecord,
  MembershipPlanCode,
  MembershipStatus,
  UserReviewRecord
} from "./models.js";

/**
 * Pure, DOM-free admin dashboard state & filtering helpers.
 * Designed to replace ad-hoc inline filtering inside `dashboard/admin.js`.
 */
export function filterMembers(
  members: ReadonlyArray<MemberRecord>,
  query: string,
  statusFilter: MembershipStatus | "all" = "all",
  planFilter: MembershipPlanCode | "all" = "all"
): ReadonlyArray<MemberRecord> {
  const normalizedQuery = query.trim().toLowerCase();
  return members.filter((member) => {
    if (statusFilter !== "all" && member.status !== statusFilter) return false;
    if (planFilter !== "all" && member.planCode !== planFilter) return false;
    if (!normalizedQuery) return true;
    const haystack = [member.uid, member.email ?? "", member.displayName ?? ""].join(" ").toLowerCase();
    return haystack.includes(normalizedQuery);
  });
}

export function filterInstallations(
  installations: ReadonlyArray<InstallationRecord>,
  query: string
): ReadonlyArray<InstallationRecord> {
  const normalizedQuery = query.trim().toLowerCase();
  if (!normalizedQuery) return installations;
  return installations.filter((item) =>
    [item.id, item.platform, item.appVersion, item.locale].join(" ").toLowerCase().includes(normalizedQuery)
  );
}

export function computeOverviewMetrics(
  members: ReadonlyArray<MemberRecord>,
  installations: ReadonlyArray<InstallationRecord>,
  reviews: ReadonlyArray<UserReviewRecord>,
  referenceNowMs: number = Date.now()
): AdminOverviewMetrics {
  const thirtyDaysMs = 30 * 24 * 60 * 60 * 1000;
  const activePlusMembers = members.filter(
    (m) => m.planCode !== "free" && m.status === "active"
  ).length;
  const pendingReviews = reviews.filter((r) => r.status === "pending").length;
  const activeInstallations30d = installations.filter((inst) => {
    const parsed = Date.parse(inst.lastSeenAt);
    return Number.isFinite(parsed) && referenceNowMs - parsed <= thirtyDaysMs;
  }).length;

  return {
    totalMembers: members.length,
    activePlusMembers,
    pendingReviews,
    activeInstallations30d
  };
}

export function formatPlanPrice(priceCents: number, currency: string, locale = "ar"): string {
  if (priceCents <= 0) return locale === "ar" ? "مجاني" : "Free";
  return new Intl.NumberFormat(locale, {
    style: "currency",
    currency,
    maximumFractionDigits: 2
  }).format(priceCents / 100);
}
