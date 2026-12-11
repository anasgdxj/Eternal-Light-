PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS membership_entitlements (
  user_uid TEXT PRIMARY KEY NOT NULL,
  plan_code TEXT NOT NULL CHECK (plan_code IN ('plus_monthly', 'plus_yearly', 'plus_lifetime')),
  status TEXT NOT NULL CHECK (status IN ('pending', 'active', 'grace_period', 'canceled', 'expired', 'revoked')),
  starts_at TEXT,
  expires_at TEXT,
  provider TEXT,
  provider_customer_id TEXT,
  provider_subscription_id TEXT,
  updated_at TEXT NOT NULL,
  CHECK (status <> 'active' OR starts_at IS NOT NULL),
  CHECK (
    status <> 'active'
    OR (plan_code = 'plus_lifetime' AND expires_at IS NULL)
    OR (plan_code <> 'plus_lifetime' AND expires_at IS NOT NULL)
  )
);

CREATE INDEX IF NOT EXISTS idx_membership_entitlements_status_expiry
  ON membership_entitlements(status, expires_at);

CREATE TABLE IF NOT EXISTS membership_orders (
  id TEXT PRIMARY KEY NOT NULL,
  user_uid TEXT NOT NULL,
  plan_code TEXT NOT NULL CHECK (plan_code IN ('plus_monthly', 'plus_yearly', 'plus_lifetime')),
  provider TEXT NOT NULL,
  provider_checkout_id TEXT,
  provider_payment_id TEXT,
  amount_minor INTEGER NOT NULL CHECK (amount_minor > 0),
  currency TEXT NOT NULL CHECK (currency GLOB '[A-Z][A-Z][A-Z]'),
  status TEXT NOT NULL CHECK (status IN ('created', 'pending', 'paid', 'failed', 'refunded', 'disputed', 'canceled')),
  created_at TEXT NOT NULL,
  paid_at TEXT,
  UNIQUE(provider, provider_checkout_id),
  UNIQUE(provider, provider_payment_id),
  CHECK (status <> 'paid' OR paid_at IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_membership_orders_user_created
  ON membership_orders(user_uid, created_at DESC);

CREATE TABLE IF NOT EXISTS membership_webhook_events (
  provider TEXT NOT NULL,
  provider_event_id TEXT NOT NULL,
  event_type TEXT NOT NULL,
  processed_at TEXT NOT NULL,
  outcome TEXT NOT NULL CHECK (outcome IN ('processed', 'ignored', 'failed')),
  PRIMARY KEY(provider, provider_event_id)
);

CREATE TABLE IF NOT EXISTS referral_codes (
  user_uid TEXT PRIMARY KEY NOT NULL,
  code TEXT NOT NULL UNIQUE,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS referrals (
  id TEXT PRIMARY KEY NOT NULL,
  referrer_uid TEXT NOT NULL,
  referred_uid TEXT NOT NULL UNIQUE,
  status TEXT NOT NULL CHECK (status IN ('pending', 'qualified', 'rewarded', 'rejected')),
  created_at TEXT NOT NULL,
  qualified_at TEXT,
  rewarded_at TEXT,
  CHECK (referrer_uid <> referred_uid)
);

CREATE INDEX IF NOT EXISTS idx_referrals_referrer_status
  ON referrals(referrer_uid, status, created_at DESC);
