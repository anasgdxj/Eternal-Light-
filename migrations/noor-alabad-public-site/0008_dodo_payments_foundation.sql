-- Dodo Payments webhook idempotency and disabled provider registration.
-- This migration does not select or activate Dodo as the default provider.
CREATE TABLE IF NOT EXISTS payment_webhook_events (
  event_id TEXT PRIMARY KEY NOT NULL,
  provider_code TEXT NOT NULL,
  event_type TEXT NOT NULL,
  payload_digest TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'received'
    CHECK (status IN ('received', 'processed', 'failed')),
  received_at TEXT NOT NULL,
  processed_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_payment_webhook_events_provider_status_received
  ON payment_webhook_events(provider_code, status, received_at DESC);
INSERT OR IGNORE INTO payment_providers (
  code, display_name, mode, is_default, supported_currencies, updated_at, updated_by
) VALUES ('dodo', 'Dodo Payments', 'disabled', 0, '["USD","EUR","TRY"]', datetime('now'), 'system');
