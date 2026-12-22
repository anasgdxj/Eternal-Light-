-- Sakeenah Plus: activation codes and per-user redemption/attempt tracking.
-- Codes are stored only as SHA-256 hashes; plaintext is shown once at creation.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS redeem_codes (
  code_hash TEXT PRIMARY KEY NOT NULL,
  plan_code TEXT NOT NULL CHECK (plan_code IN ('monthly', 'yearly', 'lifetime')),
  duration_days INTEGER CHECK (duration_days IS NULL OR (duration_days > 0 AND duration_days <= 3650)),
  max_uses INTEGER NOT NULL DEFAULT 1 CHECK (max_uses >= 1 AND max_uses <= 100000),
  used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
  is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
  expires_at TEXT,
  note TEXT,
  created_by TEXT NOT NULL,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS redeem_redemptions (
  code_hash TEXT NOT NULL,
  uid TEXT NOT NULL,
  redeemed_at TEXT NOT NULL,
  PRIMARY KEY (code_hash, uid)
);

CREATE TABLE IF NOT EXISTS redeem_attempts (
  id TEXT PRIMARY KEY NOT NULL,
  uid TEXT NOT NULL,
  created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_redeem_attempts_uid_created ON redeem_attempts(uid, created_at DESC);

-- Ownership of Google Play purchase tokens (hash of the token) to stop one purchase unlocking many accounts.
CREATE TABLE IF NOT EXISTS play_purchase_owners (
  token_hash TEXT PRIMARY KEY NOT NULL,
  uid TEXT NOT NULL,
  plan_code TEXT NOT NULL,
  order_id TEXT,
  first_seen_at TEXT NOT NULL,
  last_verified_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_play_owner_uid ON play_purchase_owners(uid);
