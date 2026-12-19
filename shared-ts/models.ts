/**
 * Shared domain contracts mirroring Cloudflare D1 (`0002_anasqor_plus.sql`),
 * `functions/_lib/membership.js`, and Android `MembershipModels.kt`.
 */
export type MembershipPlanCode = "free" | "monthly" | "yearly" | "lifetime";
export type MembershipStatus = "free" | "active" | "expired" | "revoked";
export type AccountStatus = "active" | "disabled";
export type ReviewDecision = "pending" | "approved" | "rejected";

export interface PlanFeature {
  readonly key: string;
  readonly titleAr: string;
  readonly titleEn: string;
  readonly freeIncluded: boolean;
  readonly plusIncluded: boolean;
}

export interface MembershipPlan {
  readonly code: MembershipPlanCode;
  readonly nameAr: string;
  readonly nameEn: string;
  readonly descriptionAr: string;
  readonly descriptionEn: string;
  readonly billingCycle: MembershipPlanCode;
  readonly durationDays: number | null;
  readonly priceCents: number;
  readonly currency: string;
  readonly badgeAr: string | null;
  readonly badgeEn: string | null;
  readonly isActive: boolean;
  readonly sortOrder: number;
  readonly features: ReadonlyArray<PlanFeature>;
}

export interface MemberRecord {
  readonly uid: string;
  readonly email: string | null;
  readonly displayName: string | null;
  readonly accountStatus: AccountStatus;
  readonly planCode: MembershipPlanCode;
  readonly status: MembershipStatus;
  readonly startedAt: string | null;
  readonly expiresAt: string | null;
  readonly updatedAt: string;
}

export interface InstallationRecord {
  readonly id: string;
  readonly platform: string;
  readonly appVersion: string;
  readonly locale: string;
  readonly lastSeenAt: string;
}

export interface UserReviewRecord {
  readonly id: string;
  readonly authorName: string;
  readonly rating: number;
  readonly comment: string;
  readonly status: ReviewDecision;
  readonly createdAt: string;
}

export interface AdminOverviewMetrics {
  readonly totalMembers: number;
  readonly activePlusMembers: number;
  readonly pendingReviews: number;
  readonly activeInstallations30d: number;
}

export interface ApiEnvelope<T> {
  readonly ok: boolean;
  readonly data?: T;
  readonly error?: string;
}
