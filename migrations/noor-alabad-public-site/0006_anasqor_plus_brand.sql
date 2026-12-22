-- ANASQOR PLUS — align persisted plan labels with the approved product brand.
-- Labels and display copy only: prices, entitlements, payment modes and membership states are unchanged.
-- Migration 0005 remains reserved for the Google Play Billing foundation.
-- Idempotent: safe to apply more than once.

UPDATE membership_plans
SET
  name_ar = CASE code
    WHEN 'monthly' THEN 'أَنْسَقُور بلس شهري'
    WHEN 'yearly' THEN 'أَنْسَقُور بلس سنوي'
    WHEN 'lifetime' THEN 'أَنْسَقُور بلس مدى الحياة'
    ELSE name_ar
  END,
  name_en = CASE code
    WHEN 'monthly' THEN 'ANASQOR PLUS Monthly'
    WHEN 'yearly' THEN 'ANASQOR PLUS Yearly'
    WHEN 'lifetime' THEN 'ANASQOR PLUS Lifetime'
    ELSE name_en
  END,
  description_ar = REPLACE(
    REPLACE(description_ar, 'نُور الأَبَد بلس', 'أَنْسَقُور بلس'),
    'نُور الأَبَد',
    'أَنْسَقُور'
  ),
  description_en = REPLACE(
    REPLACE(description_en, 'Noor Al-Abad Plus', 'ANASQOR PLUS'),
    'Noor Al-Abad',
    'ANASQOR'
  ),
  features_json = REPLACE(
    REPLACE(
      REPLACE(features_json, 'Noor Al-Abad Plus', 'ANASQOR PLUS'),
      'نُور الأَبَد بلس',
      'أَنْسَقُور بلس'
    ),
    'نُور الأَبَد',
    'أَنْسَقُور'
  ),
  updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
WHERE code IN ('monthly', 'yearly', 'lifetime');
