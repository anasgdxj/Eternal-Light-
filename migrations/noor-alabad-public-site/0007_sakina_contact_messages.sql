-- Sakina-only contact inbox. Additive and isolated from legacy Noor data.
CREATE TABLE IF NOT EXISTS sakina_site_contact_messages (
  id TEXT PRIMARY KEY NOT NULL,
  name TEXT NOT NULL,
  email TEXT NOT NULL,
  subject TEXT NOT NULL,
  message TEXT NOT NULL,
  created_at TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'NEW'
    CHECK (status IN ('NEW', 'READ', 'RESOLVED')),
  ip_digest TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sakina_contact_messages_status_created
  ON sakina_site_contact_messages(status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_sakina_contact_messages_ip_created
  ON sakina_site_contact_messages(ip_digest, created_at DESC);
