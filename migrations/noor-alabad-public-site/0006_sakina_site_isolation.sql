-- Sakina-only public website data.
-- Additive and idempotent: preserve all legacy Noor/ANSIT tables and records.
-- Do not copy legacy reviews or metrics into Sakina.

CREATE TABLE IF NOT EXISTS sakina_site_reviews (
  id TEXT PRIMARY KEY NOT NULL,
  display_name TEXT NOT NULL,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT NOT NULL CHECK (length(comment) BETWEEN 12 AND 400),
  status TEXT NOT NULL DEFAULT 'pending'
    CHECK (status IN ('pending', 'approved', 'rejected')),
  created_at TEXT NOT NULL,
  moderated_at TEXT,
  moderated_by TEXT
);

CREATE INDEX IF NOT EXISTS idx_sakina_site_reviews_status_created
  ON sakina_site_reviews(status, created_at DESC);

CREATE TABLE IF NOT EXISTS sakina_site_metrics (
  metric TEXT PRIMARY KEY NOT NULL,
  value INTEGER NOT NULL DEFAULT 0 CHECK (value >= 0)
);
