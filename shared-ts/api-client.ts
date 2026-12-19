import type { ApiEnvelope, MemberRecord, MembershipPlan, MembershipPlanCode } from "./models.js";

export interface NoorApiClientOptions {
  readonly baseUrl: string;
  readonly getAuthToken: () => Promise<string | null>;
  readonly timeoutMs?: number;
}

/**
 * Strongly typed REST client for Cloudflare Pages Functions (`/api/*`).
 */
export class NoorApiClient {
  private readonly baseUrl: string;
  private readonly getAuthToken: () => Promise<string | null>;
  private readonly timeoutMs: number;

  constructor(options: NoorApiClientOptions) {
    this.baseUrl = options.baseUrl.replace(/\/+$/, "");
    this.getAuthToken = options.getAuthToken;
    this.timeoutMs = options.timeoutMs ?? 12_000;
  }

  async fetchPlans(): Promise<ApiEnvelope<ReadonlyArray<MembershipPlan>>> {
    return this.request<ReadonlyArray<MembershipPlan>>("/api/plans");
  }

  async fetchAdminMembers(): Promise<ApiEnvelope<ReadonlyArray<MemberRecord>>> {
    return this.request<ReadonlyArray<MemberRecord>>("/api/admin/memberships", { auth: true });
  }

  async grantMembership(
    uid: string,
    planCode: Exclude<MembershipPlanCode, "free">,
    reason: string
  ): Promise<ApiEnvelope<MemberRecord>> {
    return this.request<MemberRecord>("/api/admin/memberships/grant", {
      method: "POST",
      auth: true,
      body: { uid, planCode, reason }
    });
  }

  async revokeMembership(uid: string, reason: string): Promise<ApiEnvelope<MemberRecord>> {
    return this.request<MemberRecord>("/api/admin/memberships/revoke", {
      method: "POST",
      auth: true,
      body: { uid, reason }
    });
  }

  private async request<T>(
    path: string,
    init: { method?: string; auth?: boolean; body?: unknown } = {}
  ): Promise<ApiEnvelope<T>> {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), this.timeoutMs);

    try {
      const headers: Record<string, string> = { Accept: "application/json" };
      if (init.body !== undefined) {
        headers["Content-Type"] = "application/json";
      }
      if (init.auth) {
        const token = await this.getAuthToken();
        if (!token) {
          return { ok: false, error: "AUTH_TOKEN_REQUIRED" };
        }
        headers["Authorization"] = `Bearer ${token}`;
      }

      const response = await fetch(`${this.baseUrl}${path}`, {
        method: init.method ?? "GET",
        headers,
        body: init.body !== undefined ? JSON.stringify(init.body) : undefined,
        signal: controller.signal
      });

      const payload = (await response.json().catch(() => null)) as T | { error?: string } | null;
      if (!response.ok) {
        const errorMsg =
          payload && typeof payload === "object" && "error" in payload && typeof payload.error === "string"
            ? payload.error
            : `HTTP_${response.status}`;
        return { ok: false, error: errorMsg };
      }

      return { ok: true, data: payload as T };
    } catch (error) {
      const message = error instanceof Error ? error.message : "NETWORK_ERROR";
      return { ok: false, error: message };
    } finally {
      clearTimeout(timer);
    }
  }
}
