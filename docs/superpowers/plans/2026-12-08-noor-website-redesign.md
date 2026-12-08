# إعادة تصميم موقع نُور الأَبَد — خطة التنفيذ

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans or implement task-by-task with verification. Steps use checkbox syntax.

**Goal:** إعادة تصميم الموقع التعريفي الحالي كتجربة عربية تحريرية غامرة، مع الحفاظ على التنزيل والتحديث ولوحة الإدارة وتجربة التلفاز.

**Architecture:** الاستمرار في الموقع الثابت الحالي داخل `website/` باستخدام HTML وCSS وVanilla JavaScript. إعادة ترتيب المحتوى في الصفحة الرئيسية، وإعادة بناء نظام التصميم المتجاوب، ثم تقوية حالات التحميل الاحتياطية في منطق التنزيل دون تغيير عقود الروابط.

**Tech Stack:** HTML5, CSS, Vanilla JavaScript, GitHub Actions validation, Cloudflare Pages.

**Spec:** `docs/superpowers/specs/noor-website-redesign.md`

## Global Constraints
- لا تعديل على `website/admin/**` أو `website/tv/**` أو ملفات Android.
- إبقاء `https://noor-alabad.pages.dev/downloads/app-release.apk` رابط تنزيل احتياطي صالحاً.
- إبقاء `https://noor-alabad.pages.dev/update.json` مصدر بيانات الإصدار.
- لا إضافة إطار عمل أو اعتماد جديد.
- الحفاظ على RTL، اللغة العربية، دعم لوحة المفاتيح وتقليل الحركة.

## Review Focus
- شاشة هاتف بعرض 320–360px: لا تمرير أفقي أو أزرار تنزيل متداخلة.
- فشل تحميل update.json أو انتهاء مهلة الشبكة: يظل رابط APK الثابت فعالاً ولا تظهر بيانات إصدار غير مؤكدة على أنها حديثة.
- وجود تفضيل ثيم محفوظ أو فشل localStorage: تعمل الصفحة بالثيم الافتراضي دون خطأ.
- تفعيل prefers-reduced-motion: لا تختفي عناصر المحتوى بسبب تأثيرات reveal.
- روابط لوحة الإدارة وTV: تبقى على المسارات الحالية ولا يعاد توجيهها.

---

### Task 1: إعادة هيكلة المحتوى والـHTML

**Files:**
- Modify: `website/index.html`
- Keep unchanged: `website/admin/**`, `website/tv/**`

**Interfaces:**
- الصفحة تحتفظ بمعرفات الروابط العامة: `vision`, `features`, `sanctuary`, `quran`, `screens`, `privacy`, `download`.
- تبقى عناصر التحكم ذات المعرفات: `theme-toggle`, `menu-toggle`, `mobile-nav`, `share-site`, `current-year`, `seal-version`, `release-version`, `download-detail`, `build-status`.

- [ ] **Step 1:** جرد IDs والروابط الحالية قبل التعديل وحفظ قائمة المقارنة.
- [ ] **Step 2:** إعادة ترتيب الـhero ليعرض وعد المنتج، معاينة التطبيق، تنزيل APK، ومسار التلفاز بوضوح.
- [ ] **Step 3:** تنظيم المزايا إلى أقسام تحريرية متمايزة، مع الاحتفاظ بكل شرح وظيفي حالي.
- [ ] **Step 4:** إضافة مسار واضح للخصوصية ومصادر المحتوى ومتطلبات التثبيت والتنزيل.
- [ ] **Step 5:** فحص IDs وروابط anchors والتأكد من عدم حذف عناصر التحكم المطلوبة.

### Task 2: بناء نظام بصري متجاوب

**Files:**
- Modify: `website/styles.css`

**Interfaces:**
- الألوان والخطوط عبر CSS custom properties في `:root` و`:root[data-theme="dark"]`.
- نقاط التحول تدعم 320px و360px و768px و1024px و1440px.
- احترام `prefers-reduced-motion`.

- [ ] **Step 1:** تثبيت tokens للألوان، المسافات، الحواف، الظلال، أحجام الخطوط وعرض المحتوى.
- [ ] **Step 2:** بناء الهيدر والـhero بأسلوب تحريري غامر مع معاينة هاتف واضحة.
- [ ] **Step 3:** تصميم أقسام المزايا والقرآن والعبادة والشاشات والخصوصية والتنزيل بأنماط تخطيط مختلفة، لا شبكة بطاقات مكررة.
- [ ] **Step 4:** ضبط الهاتف واللوحي والشاشات العريضة، وحالات overflow والـfocus والـcontrast.
- [ ] **Step 5:** اختبار توازن الوضعين الفاتح والداكن وتقليل الحركة.

### Task 3: تحصين التفاعلات والتنزيل

**Files:**
- Modify: `website/script.js`

**Interfaces:**
- `LATEST_APK_URL` يظل رابط الاحتياط الرسمي.
- `RELEASES_API` يظل manifest الرسمي.
- لا يتغير عقد DOM لعناصر الثيم والقائمة والمشاركة والتنزيل.

- [ ] **Step 1:** مراجعة جميع selectors المستخدمة ومطابقتها مع HTML الجديد.
- [ ] **Step 2:** توحيد تحديث جميع أزرار التنزيل بعد نجاح manifest، مع التحقق من origin.
- [ ] **Step 3:** جعل fallback واضحاً دون عرض رقم إصدار قديم على أنه أحدث إصدار.
- [ ] **Step 4:** اختبار قائمة الهاتف، Escape، إغلاق القائمة بعد النقر، الثيم المحفوظ، والمشاركة.
- [ ] **Step 5:** تشغيل `node --check website/script.js`.

### Task 4: التحقق قبل النشر

**Files:**
- Test: `.github/workflows/website-pages.yml`
- Verify: جميع ملفات `website/` المتأثرة

- [ ] **Step 1:** تشغيل فحوص GitHub Actions الحالية للروابط والـIDs وRTL وCSS وSVG وTV.
- [ ] **Step 2:** إضافة فحوص قبول صغيرة إذا كشف الاختبار فجوة، دون توسيع نطاق النشر.
- [ ] **Step 3:** فحص diff للتأكد من عدم تغيير admin وTV وAndroid.
- [ ] **Step 4:** فحص الموقع المنشور على Cloudflare Pages بعد نجاح النشر.
- [ ] **Step 5:** اختبار روابط APK وupdate.json من الموقع المنشور، وتسجيل SHA ونتيجة الـworkflow.

## خطة النشر
العمل على فرع مستقل `redesign/website-experience-2026`، ثم فتح Pull Request إلى `main`. لا دمج ولا نشر إنتاجي قبل اجتياز التحقق ومراجعة التغييرات.
