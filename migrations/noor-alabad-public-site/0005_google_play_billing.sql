-- Google Play purchase ledger for ANASQOR.
-- This migration does not grant PLUS access. Only a server-verified purchase flow may
-- update memberships after calling Google Play Developer API.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS google_play_purchases (
  id TEXT PRIMARY KEY NOT NULL,
  uid TEXT NOT NULL REFERENCES app_users(uid) ON DELETE CASCADE,
  package_name TEXT NOT NULL,
  product_id TEXT NOT NULL,
  product_type TEXT NOT NULL CHECK (product_type IN ('subscription', 'one_time')),
  plan_code TEXT NOT NULL CHECK (plan_code IN ('monthly', 'yearly', 'lifetime')),
  purchase_token_hash TEXT NOT NULL UNIQUE,
  purchase_token_ciphertext TEXT NOT NULL,
  purchase_state TEXT NOT NULL CHECK (
    purchase_state IN ('pending', 'active', 'canceled', 'grace_period', 'on_hold', 'paused', 'expired', 'revoked', 'refunded', 'unknown')
  ),
  order_id TEXT,
  linked_purchase_token_hash TEXT,
  started_at TEXT,
  expires_at TEXT,
  acknowledged INTEGER NOT NULL DEFAULT 0 CHECK (acknowledged IN (0, 1)),
  verified_at TEXT NOT NULL,
  last_reconciled_at TEXT NOT NULL,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_google_play_purchases_uid_state
  ON google_play_purchases(uid, purchase_state);

CREATE INDEX IF NOT EXISTS idx_google_play_purchases_expiry
  ON google_play_purchases(expires_at);

CREATE UNIQUE INDEX IF NOT EXISTS idx_google_play_purchases_order
  ON google_play_purchases(order_id)
  WHERE order_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS google_play_notifications (
  message_id TEXT PRIMARY KEY NOT NULL,
  notification_type TEXT NOT NULL,
  purchase_token_hash TEXT,
  package_name TEXT,
  event_time_millis INTEGER,
  processing_status TEXT NOT NULL DEFAULT 'received'
    CHECK (processing_status IN ('received', 'processed', 'ignored', 'failed')),
  received_at TEXT NOT NULL,
  processed_at TEXT,
  error_code TEXT
);

CREATE INDEX IF NOT EXISTS idx_google_play_notifications_status
  ON google_play_notifications(processing_status, received_at);
