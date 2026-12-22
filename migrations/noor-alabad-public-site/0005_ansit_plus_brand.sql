-- ANSIT brand alignment for public PLUS plan labels.
-- Labels only: preserve plan codes, prices, currencies, billing cycles and entitlements.
UPDATE membership_plans
SET
  name_ar = CASE code
    WHEN 'monthly' THEN 'أنصتْ بلس — شهري'
    WHEN 'yearly' THEN 'أنصتْ بلس — سنوي'
    WHEN 'lifetime' THEN 'أنصتْ بلس — دائم'
    ELSE name_ar
  END,
  name_en = CASE code
    WHEN 'monthly' THEN 'ANSIT Plus Monthly'
    WHEN 'yearly' THEN 'ANSIT Plus Yearly'
    WHEN 'lifetime' THEN 'ANSIT Plus Lifetime'
    ELSE name_en
  END,
  description_en = CASE code
    WHEN 'lifetime' THEN 'One-time lifetime access to all ANSIT Plus features without renewal.'
    ELSE description_en
  END,
  features_json = REPLACE(
    REPLACE(features_json, 'نُور الأَبَد بلس', 'أنصتْ بلس'),
    'Noor Al-Abad Plus',
    'ANSIT Plus'
  ),
  updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now'),
  updated_by = 'ansit-brand-migration'
WHERE code IN ('monthly', 'yearly', 'lifetime');
