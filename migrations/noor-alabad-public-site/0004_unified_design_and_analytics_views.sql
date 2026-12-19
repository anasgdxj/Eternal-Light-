-- Noor Al-Abad / ANASQOR — Unified Analytics & Operational Read Views (Cloudflare D1 / SQLite)
-- Safe idempotent migration extending 0002_anasqor_plus.sql without modifying existing records.

PRAGMA foreign_keys = ON;

-- 1. Active & Expiring Memberships Read View (Powers Admin Dashboard & Analytics)
CREATE VIEW IF NOT EXISTS v_active_memberships_summary AS
SELECT
  m.plan_code,
  m.status,
  COUNT(*) AS member_count,
  MIN(m.started_at) AS earliest_start,
  MAX(m.updated_at) AS last_updated
FROM memberships m
INNER JOIN app_users u ON u.uid = m.uid
WHERE u.account_status = 'active'
GROUP BY m.plan_code, m.status;

-- 2. Recent Member Directory View (Joins account status + membership state cleanly)
CREATE VIEW IF NOT EXISTS v_member_directory AS
SELECT
  u.uid,
  u.email,
  u.display_name,
  u.account_status,
  u.role,
  COALESCE(m.plan_code, 'free') AS plan_code,
  COALESCE(m.status, 'free') AS membership_status,
  m.started_at,
  m.expires_at,
  COALESCE(m.updated_at, u.updated_at) AS updated_at,
  u.last_seen_at
FROM app_users u
LEFT JOIN memberships m ON m.uid = u.uid;

-- 3. Payment Readiness Summary View
CREATE VIEW IF NOT EXISTS v_payment_readiness_summary AS
SELECT
  p.code AS provider_code,
  p.display_name,
  p.mode,
  p.is_default,
  COUNT(t.id) AS total_transactions,
  SUM(CASE WHEN t.status = 'verified' THEN t.amount_cents ELSE 0 END) AS verified_revenue_cents
FROM payment_providers p
LEFT JOIN payment_transactions t ON t.provider_code = p.code
GROUP BY p.code, p.display_name, p.mode, p.is_default;

-- 4. Covering index for fast dashboard sorting by last seen timestamp
CREATE INDEX IF NOT EXISTS idx_app_users_last_seen
  ON app_users(last_seen_at DESC);

CREATE INDEX IF NOT EXISTS idx_memberships_updated_at
  ON memberships(updated_at DESC);
