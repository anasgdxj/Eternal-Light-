# وثيقة التسليم المعماري — نُور الأَبَد (ANASQOR) v2.0

## 1. نظرة عامة على البنية متعددة اللغات (Polyglot Architecture)

| الطبقة | اللغة / التقنية | المسار | الدور |
| :--- | :--- | :--- | :--- |
| **تطبيق أندرويد** | **Kotlin + Jetpack Compose** | `app/src/main/java/com/example/` | الواجهات الحديثة (RTL & Adaptive)، التنقل، `StateFlow/ViewModel`، خدمات النظام (`BlurShieldForegroundService`, `BlurTileService`, `OverlayBlurController`, Widgets, TV) |
| **تسريع المعالجة المحلية** | **C++20 (NDK / JNI) + CMake** | `app/src/main/cpp/` | معالجة محلية سريعة للإطارات (YCbCr skin-ratio & in-place mosaic pixelation) مع جسر `NativeBlurKernelBridge.kt` يوفر بديلاً مطابقاً بـ Kotlin عند عدم توفر NDK |
| **نظام التصميم المشترك** | **JSON + CSS Custom Properties + Kotlin** | `design-system/`, `app/src/main/java/com/example/ui/theme/NoorDesignTokens.kt` | مصدر حقيقة موحد للألوان، الخطوط، المسافات، الانحناءات، وتأثيرات Liquid Glass |
| **طبقة الويب والإدارة والـ API** | **TypeScript + HTML5 + CSS3** | `shared-ts/`, `tsconfig.json`, `website/`, `dashboard/`, `functions/` | نماذج بيانات صارمة (`models.ts`)، عميل API (`api-client.ts`)، ومنطق لوحة الإدارة (`admin-view-model.ts`) |
| **قواعد البيانات والهجرات** | **SQL (Cloudflare D1 / SQLite)** | `migrations/noor-alabad-public-site/` | مخطط العضويات والتدقيق (`0002_anasqor_plus.sql`) ومناظر التحليلات والفهارس (`0004_unified_design_and_analytics_views.sql`) |

---

## 2. هيكل الملفات الجديدة والمحدّثة

### أ. نظام التصميم الموحد (Design System)
- `design-system/tokens.json`: المصدر المركزي لجميع القيم (5 أوضاع إضاءة، الخطوط، المسافات، الحواف، والحركة).
- `design-system/noor-tokens.css`: متغيرات CSS متوافقة مع `tokens.json`.
- `app/src/main/java/com/example/ui/theme/NoorDesignTokens.kt`: ثوابت Kotlin (`Spacing`, `Radii`, `Elevation`, `Stroke`, `Glass`, `Motion`).
- تم توحيد لوحة الألوان داخل `website/styles.css`، `website/index.html`، `dashboard/admin.css`، و`dashboard/index.html` لتطابق أندرويد `Color.kt`.

### ب. واجهات البوابة الرئيسية (Android Compose)
- `app/src/main/java/com/example/ui/screens/portal/PortalHeroPrayerCard.kt`: استخدام `NoorDesignTokens` وإضافة مؤشر النسبة المئوية للفاصل الزمني بين الصلوات.
- `app/src/main/java/com/example/ui/screens/portal/PortalDailyProgressRow.kt`: توحيد المسافات والحواف والحد الأدنى للارتفاع.
- `app/src/main/java/com/example/ui/screens/portal/PortalQuickAccessGrid.kt`: توحيد المسافات وإضافة شارة عدد العوالم (`10`).

### ج. محرك درع التغبيش الذكي (C++20 + Kotlin JNI Bridge)
- `app/src/main/cpp/noor_blur_kernel.h` & `noor_blur_kernel.cpp`: خوارزميات YCbCr لقياس التعرض ونظام تغبيش الموزاييك داخل الذاكرة دون كتابة أو رفع أي صورة.
- `app/src/main/cpp/CMakeLists.txt`: ملف بناء CMake الجاهز للـ Android NDK.
- `app/src/main/java/com/example/blurshield/engine/NativeBlurKernelBridge.kt`: تحميل آمن لمكتبة `noor_blur_kernel` مع fallback متطابق بلغة Kotlin.
- `app/src/main/java/com/example/blurshield/engine/ContentDetectionEngine.kt`: ربط إشارة التعرض المحلية كحارس إضافي في وضعي `STRICT` و`KIDS_LOCK`.
- `app/src/test/java/com/example/NativeBlurKernelBridgeTest.kt`: اختبارات JVM للتحقق من صحة التحليل والتغبيش.

### د. طبقة TypeScript وقواعد البيانات (SQL)
- `tsconfig.json`: إعداد TypeScript صارم (`strict: true`).
- `shared-ts/tokens.ts`: رموز التصميم مع دالة `resolveMoodByHour(hour24)`.
- `shared-ts/models.ts`: واجهات العضويات والخطط والمراجعات والتثبيتات ومغلفات الـ API.
- `shared-ts/api-client.ts`: عميل `NoorApiClient` بمهلة زمنية وإدارة `Bearer Token`.
- `shared-ts/admin-view-model.ts`: دوال تصفية وإحصاءات نقية بدون اعتماد على DOM.
- `migrations/noor-alabad-public-site/0004_unified_design_and_analytics_views.sql`: 3 views (`v_active_memberships_summary`, `v_member_directory`, `v_payment_readiness_summary`) وفهارس أداء.

---

## 3. نظام الألوان الموحد (5 أوضاع إضاءة)

| الوضع | الخلفية | السطح | الذهبي | الزمردي | النص الأساسي |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Sacred Night** (الليل القدسي) | `#070A0E` | `#11161D` | `#DAB166` | `#5FC2A2` | `#F6F5F0` |
| **Morning Light** (النور الصباحي) | `#F6F3EB` | `#FCFBF7` | `#8F6518` | `#155D49` | `#121C18` |
| **Fajr Dawn** (فجرٌ وسكينة) | `#071014` | `#0F1B21` | `#E2BE78` | `#62C4AA` | `#F1F6F7` |
| **Asr Amber** (أصيلٌ دافئ) | `#F5EFE4` | `#FFFCF7` | `#995912` | `#475C2E` | `#1E1914` |
| **Maghrib Dusk** (شفقُ الغروب) | `#0D0A11` | `#16121C` | `#E6A060` | `#CA806B` | `#F8F3F1` |

---

## 4. الخطوط المعتمدة (Typography)
- **خط الواجهة الافتراضي:** `Cairo`
- **خطوط الواجهة البديلة:** `Tajawal` · `Almarai` · `IBM Plex Sans Arabic` · `Noto Naskh Arabic`
- **خط المصحف والآيات:** `Amiri` (مع `Noto Naskh Arabic` كبديل)

---

## 5. إرشادات التشغيل للمطور القادم

### تفعيل تسريع C++ (NDK) محلياً
بيئة البناء السحابية الحالية لا تحتوي على NDK/CMake مثبّت، لذا يعمل التطبيق تلقائياً عبر المسار الاحتياطي السريع في Kotlin. لتفعيل مكتبة `.so` الأصلية محلياً بعد تثبيت NDK:
أضف داخل `android { ... }` في `app/build.gradle.kts`:
```kotlin
externalNativeBuild {
    cmake {
        path = file("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
    }
}
```

### التحقق من طبقة TypeScript
```bash
npx tsc --noEmit
```

### التحقق من هجرات SQL (Cloudflare D1)
```bash
wrangler d1 execute <DB_NAME> --file=migrations/noor-alabad-public-site/0004_unified_design_and_analytics_views.sql
```
