-- Restore the established Noor Al-Abad name in already-created PLUS plans.
-- This migration changes labels only. It does not activate payments or change prices/entitlements.

UPDATE membership_plans
SET
  name_ar = CASE code
    WHEN 'monthly' THEN 'نُور الأَبَد بلس شهري'
    WHEN 'yearly' THEN 'نُور الأَبَد بلس سنوي'
    WHEN 'lifetime' THEN 'نُور الأَبَد بلس دائم'
    ELSE name_ar
  END,
  name_en = CASE code
    WHEN 'monthly' THEN 'Noor Al-Abad Plus Monthly'
    WHEN 'yearly' THEN 'Noor Al-Abad Plus Yearly'
    WHEN 'lifetime' THEN 'Noor Al-Abad Plus Lifetime'
    ELSE name_en
  END,
  description_en = REPLACE(description_en, 'ANASQOR PLUS', 'Noor Al-Abad Plus'),
  features_json = REPLACE(
    REPLACE(features_json, 'ANASQOR PLUS', 'Noor Al-Abad Plus'),
    'شارة داعم Noor Al-Abad Plus',
    'شارة داعم نُور الأَبَد بلس'
  ),
  features_json = REPLACE(features_json, 'أَنْسَقُور', 'نُور الأَبَد')
  ),
  updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
WHERE code IN ('monthly', 'yearly', 'lifetime');
