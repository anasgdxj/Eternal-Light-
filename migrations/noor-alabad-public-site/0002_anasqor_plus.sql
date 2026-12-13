-- Noor Al-Abad Plus Membership, Cloud Sync, Audit & Disabled Payment Schema (Cloudflare D1 / SQLite)

PRAGMA foreign_keys = ON;

-- 1. Registered User Accounts (Unified identity via Firebase Auth UID across Website & Android)
CREATE TABLE IF NOT EXISTS app_users (
  uid TEXT PRIMARY KEY NOT NULL,
  email TEXT,
  display_name TEXT,
  account_status TEXT NOT NULL DEFAULT 'active'
    CHECK (account_status IN ('active', 'disabled')),
  role TEXT NOT NULL DEFAULT 'user'
    CHECK (role IN ('user', 'admin')),
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  last_seen_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_app_users_email
  ON app_users(email);

CREATE INDEX IF NOT EXISTS idx_app_users_status
  ON app_users(account_status);

-- 2. Dynamic Membership Plans Catalog (Manageable from Private Admin Dashboard)
CREATE TABLE IF NOT EXISTS membership_plans (
  code TEXT PRIMARY KEY NOT NULL
    CHECK (code IN ('free', 'monthly', 'yearly', 'lifetime')),
  name_ar TEXT NOT NULL,
  name_en TEXT NOT NULL,
  description_ar TEXT NOT NULL,
  description_en TEXT NOT NULL,
  billing_cycle TEXT NOT NULL
    CHECK (billing_cycle IN ('free', 'monthly', 'yearly', 'lifetime')),
  duration_days INTEGER
    CHECK (duration_days IS NULL OR duration_days > 0),
  price_cents INTEGER NOT NULL DEFAULT 0
    CHECK (price_cents >= 0),
  currency TEXT NOT NULL DEFAULT 'USD'
    CHECK (length(currency) = 3),
  badge_ar TEXT,
  badge_en TEXT,
  features_json TEXT NOT NULL,
  is_active INTEGER NOT NULL DEFAULT 1
    CHECK (is_active IN (0, 1)),
  sort_order INTEGER NOT NULL DEFAULT 0,
  updated_at TEXT NOT NULL,
  updated_by TEXT
);

INSERT OR IGNORE INTO membership_plans (
  code, name_ar, name_en, description_ar, description_en,
  billing_cycle, duration_days, price_cents, currency,
  badge_ar, badge_en, features_json, is_active, sort_order, updated_at, updated_by
) VALUES
(
  'free',
  'العضوية المجانية',
  'Free Membership',
  'جميع العبادات الأساسية مجانية بالكامل مدى الحياة دون إعلانات.',
  'All core Islamic worship tools 100% free forever with zero ads.',
  'free',
  NULL,
  0,
  'USD',
  'أساسي ومجاني',
  'Core Free',
  '[{"key":"core_quran_adhkar","titleAr":"المصحف، التفسير، الأذكار، المواقيت، القبلة، المسبحة","titleEn":"Quran, Tafsir, Adhkar, Prayer Times, Qibla & Tasbih","freeIncluded":true,"plusIncluded":true},{"key":"core_fonts_icons","titleAr":"الخط الأساسي والأيقونة الرسمية + ٨ أنماط للجزيرة العائمة","titleEn":"Primary fonts, default app icon & 8 floating dhikr styles","freeIncluded":true,"plusIncluded":true},{"key":"limited_custom_reminders","titleAr":"تنبيهات الصلاة والأذكار + حتى تنبيهين مخصصين","titleEn":"Prayer & Adhkar alerts + up to 2 custom reminders","freeIncluded":true,"plusIncluded":true}]',
  1,
  1,
  '2026-12-13T00:00:00.000Z',
  'system'
),
(
  'monthly',
  'نُور الأَبَد بلس شهري',
  'Noor Al-Abad Plus Monthly',
  'مزامنة سحابية عبر أجهزتك وجميع الخطوط والأيقونات والأنماط المتقدمة.',
  'Cloud sync across devices plus all typography, app icons, and advanced styles.',
  'monthly',
  30,
  299,
  'USD',
  'مرن شهرياً',
  'Flexible Monthly',
  '[{"key":"cloud_backup_sync","titleAr":"مزامنة سحابية للختمة والمحفوظات بين الهاتف والموقع","titleEn":"Multi-device cloud sync for Khatmah, bookmarks & favorites","freeIncluded":false,"plusIncluded":true},{"key":"premium_typography_and_icons","titleAr":"حزمة الخطوط الكاملة (٥ خطوط) وأيقونات التطبيق البديلة","titleEn":"Full typography pack (5 fonts) & alternate launcher icons","freeIncluded":false,"plusIncluded":true},{"key":"all_floating_overlay_styles","titleAr":"جميع أنماط الجزيرة العائمة للأذكار (٣٠ نمطاً)","titleEn":"All 30 Dynamic Floating Dhikr overlay styles","freeIncluded":false,"plusIncluded":true},{"key":"unlimited_custom_reminders","titleAr":"تنبيهات دفع يومية مخصصة غير محدودة","titleEn":"Unlimited custom daily push reminders","freeIncluded":false,"plusIncluded":true},{"key":"extended_khatmah_analytics","titleAr":"تحليلات متقدمة لوتيرة الختمة والورد","titleEn":"Advanced Khatmah pace & habit analytics","freeIncluded":false,"plusIncluded":true}]',
  1,
  2,
  '2026-12-13T00:00:00.000Z',
  'system'
),
(
  'yearly',
  'نُور الأَبَد بلس سنوي',
  'Noor Al-Abad Plus Yearly',
  'الخيار الأفضل قيمةً لمتابعة وردك ومزامنة حسابك طوال العام.',
  'Best annual value with uninterrupted cloud sync and all customization tools.',
  'yearly',
  365,
  2499,
  'USD',
  'الأكثر توفيراً',
  'Best Value',
  '[{"key":"cloud_backup_sync","titleAr":"مزامنة سحابية للختمة والمحفوظات بين الهاتف والموقع","titleEn":"Multi-device cloud sync for Khatmah, bookmarks & favorites","freeIncluded":false,"plusIncluded":true},{"key":"premium_typography_and_icons","titleAr":"حزمة الخطوط الكاملة (٥ خطوط) وأيقونات التطبيق البديلة","titleEn":"Full typography pack (5 fonts) & alternate launcher icons","freeIncluded":false,"plusIncluded":true},{"key":"all_floating_overlay_styles","titleAr":"جميع أنماط الجزيرة العائمة للأذكار (٣٠ نمطاً)","titleEn":"All 30 Dynamic Floating Dhikr overlay styles","freeIncluded":false,"plusIncluded":true},{"key":"unlimited_custom_reminders","titleAr":"تنبيهات دفع يومية مخصصة غير محدودة","titleEn":"Unlimited custom daily push reminders","freeIncluded":false,"plusIncluded":true},{"key":"extended_khatmah_analytics","titleAr":"تحليلات متقدمة لوتيرة الختمة والورد","titleEn":"Advanced Khatmah pace & habit analytics","freeIncluded":false,"plusIncluded":true}]',
  1,
  3,
  '2026-12-13T00:00:00.000Z',
  'system'
),
(
  'lifetime',
  'نُور الأَبَد بلس دائم',
  'Noor Al-Abad Plus Lifetime',
  'دعم دائم للمشروع مع تفعيل كامل لمزايا بلس دون تجديد.',
  'One-time lifetime access to all Noor Al-Abad Plus features without renewal.',
  'lifetime',
  NULL,
  5999,
  'USD',
  'عضوية دائمة',
  'Lifetime Access',
  '[{"key":"cloud_backup_sync","titleAr":"مزامنة سحابية للختمة والمحفوظات بين الهاتف والموقع","titleEn":"Multi-device cloud sync for Khatmah, bookmarks & favorites","freeIncluded":false,"plusIncluded":true},{"key":"premium_typography_and_icons","titleAr":"حزمة الخطوط الكاملة (٥ خطوط) وأيقونات التطبيق البديلة","titleEn":"Full typography pack (5 fonts) & alternate launcher icons","freeIncluded":false,"plusIncluded":true},{"key":"all_floating_overlay_styles","titleAr":"جميع أنماط الجزيرة العائمة للأذكار (٣٠ نمطاً)","titleEn":"All 30 Dynamic Floating Dhikr overlay styles","freeIncluded":false,"plusIncluded":true},{"key":"unlimited_custom_reminders","titleAr":"تنبيهات دفع يومية مخصصة غير محدودة","titleEn":"Unlimited custom daily push reminders","freeIncluded":false,"plusIncluded":true},{"key":"extended_khatmah_analytics","titleAr":"تحليلات متقدمة لوتيرة الختمة والورد","titleEn":"Advanced Khatmah pace & habit analytics","freeIncluded":false,"plusIncluded":true},{"key":"plus_supporter_badge","titleAr":"شارة داعم نُور الأَبَد بلس وأولوية المزايا المستقبلية","titleEn":"Noor Al-Abad Plus supporter badge & early future features","freeIncluded":false,"plusIncluded":true}]',
  1,
  4,
  '2026-12-13T00:00:00.000Z',
  'system'
);

-- 3. Authoritative User Memberships (Server-side Source of Truth)
CREATE TABLE IF NOT EXISTS memberships (
  uid TEXT PRIMARY KEY NOT NULL REFERENCES app_users(uid) ON DELETE CASCADE,
  plan_code TEXT NOT NULL DEFAULT 'free'
    CHECK (plan_code IN ('free', 'monthly', 'yearly', 'lifetime')),
  status TEXT NOT NULL DEFAULT 'free'
    CHECK (status IN ('free', 'active', 'expired', 'revoked')),
  source TEXT NOT NULL DEFAULT 'system'
    CHECK (source IN ('system', 'admin_manual', 'payment_webhook', 'promo')),
  started_at TEXT,
  expires_at TEXT,
  revoked_at TEXT,
  revoked_reason TEXT,
  updated_at TEXT NOT NULL,
  updated_by TEXT NOT NULL DEFAULT 'system',
  note TEXT
);

CREATE INDEX IF NOT EXISTS idx_memberships_plan_status
  ON memberships(plan_code, status);

CREATE INDEX IF NOT EXISTS idx_memberships_expires
  ON memberships(expires_at);

-- 4. PLUS Multi-device Cloud Sync State (Gated behind active PLUS entitlement on server)
CREATE TABLE IF NOT EXISTS user_cloud_sync (
  uid TEXT PRIMARY KEY NOT NULL REFERENCES app_users(uid) ON DELETE CASCADE,
  schema_version INTEGER NOT NULL DEFAULT 1,
  payload_json TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

-- 5. Immutable Membership & Admin Audit Logs
CREATE TABLE IF NOT EXISTS membership_audit_logs (
  id TEXT PRIMARY KEY NOT NULL,
  target_uid TEXT NOT NULL,
  actor_uid TEXT NOT NULL,
  actor_role TEXT NOT NULL
    CHECK (actor_role IN ('admin', 'system', 'webhook', 'user')),
  action TEXT NOT NULL
    CHECK (action IN (
      'grant',
      'extend',
      'revoke',
      'expire_sync',
      'account_disabled',
      'account_enabled',
      'plan_updated',
      'payment_blocked'
    )),
  previous_plan TEXT,
  new_plan TEXT,
  previous_status TEXT,
  new_status TEXT,
  previous_expires_at TEXT,
  new_expires_at TEXT,
  reason TEXT,
  metadata_json TEXT,
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_target_created
  ON membership_audit_logs(target_uid, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_created
  ON membership_audit_logs(created_at DESC);

-- 6. Provider-Agnostic International Payment Readiness (DISABLED BY DEFAULT)
CREATE TABLE IF NOT EXISTS payment_providers (
  code TEXT PRIMARY KEY NOT NULL,
  display_name TEXT NOT NULL,
  mode TEXT NOT NULL DEFAULT 'disabled'
    CHECK (mode IN ('disabled', 'sandbox', 'live')),
  is_default INTEGER NOT NULL DEFAULT 0
    CHECK (is_default IN (0, 1)),
  supported_currencies TEXT NOT NULL DEFAULT '["USD","EUR","TRY"]',
  updated_at TEXT NOT NULL,
  updated_by TEXT NOT NULL DEFAULT 'system'
);

INSERT OR IGNORE INTO payment_providers (
  code, display_name, mode, is_default, supported_currencies, updated_at, updated_by
) VALUES
(
  'international_gateway',
  'International Payment Gateway (Pending Official Activation)',
  'disabled',
  1,
  '["USD","EUR","TRY"]',
  '2026-12-13T00:00:00.000Z',
  'system'
),
(
  'iyzico_tr',
  'iyzico (Not Activated / Individual Readiness Stub)',
  'disabled',
  0,
  '["TRY","USD","EUR"]',
  '2026-12-13T00:00:00.000Z',
  'system'
),
(
  'paddle_global',
  'Paddle / LemonSqueezy MoR Adapter Stub (Not Activated)',
  'disabled',
  0,
  '["USD","EUR"]',
  '2026-12-13T00:00:00.000Z',
  'system'
);

-- 7. Payment Transactions & Webhook Idempotency Log (Never stores card numbers or PAN/CVV)
CREATE TABLE IF NOT EXISTS payment_transactions (
  id TEXT PRIMARY KEY NOT NULL,
  uid TEXT NOT NULL,
  provider_code TEXT NOT NULL,
  provider_session_id TEXT,
  webhook_event_id TEXT,
  plan_code TEXT NOT NULL
    CHECK (plan_code IN ('monthly', 'yearly', 'lifetime')),
  amount_cents INTEGER NOT NULL CHECK (amount_cents >= 0),
  currency TEXT NOT NULL CHECK (length(currency) = 3),
  status TEXT NOT NULL
    CHECK (status IN ('disabled_rejected', 'pending', 'verified', 'failed', 'refunded', 'canceled')),
  raw_status_summary TEXT,
  created_at TEXT NOT NULL,
  verified_at TEXT
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_tx_provider_session
  ON payment_transactions(provider_code, provider_session_id)
  WHERE provider_session_id IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_tx_webhook_event
  ON payment_transactions(provider_code, webhook_event_id)
  WHERE webhook_event_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_payment_tx_uid_created
  ON payment_transactions(uid, created_at DESC);
