# موقع سكينة

موقع سكينة التعريفي: العربية هي اللغة الافتراضية مع إمكانية التبديل إلى الإنجليزية. الموقع منفصل عن تطبيق Android؛ وتبقى ملفات Kotlin وGradle وإعدادات توقيع APK خارج نطاق إعادة تصميم الواجهة.

## البنية

- `index.html`: الصفحة الرئيسية التحريرية الجديدة لسكينة.
- `ansit-home.css` و`ansit-home.js`: هوية الصفحة الرئيسية، التجاوب، تبديل العربية والإنجليزية، والقائمة والحركات.
- `assets/ansit-khatmah-screen.jpg` و`assets/ansit-prayer-screen.jpg`: صور الشاشتين المستخدمتين في عرض التطبيق.
- `styles.css` و`script.js` وملفات `home-*`: موارد الصفحات والوظائف الأخرى التي بقيت خارج إعادة التصميم.
- `assets/mark.svg`: علامة سكينة.
- `tv/`: تجربة الشاشة الكبيرة للمتصفحات المدمجة في شاشات Samsung وLG، وتشمل قارئ المصحف والأذكار والتحكم بالريموت.

## النشر عبر GitHub Pages

بعد دمج هذا الفرع في `main`:

1. افتح إعدادات المستودع في GitHub.
2. انتقل إلى **Pages**.
3. في **Build and deployment** اختر **GitHub Actions** كمصدر.
4. افتح **Actions → Website Pages → Run workflow** وشغّل سير النشر مرة واحدة.

سيتحقق سير العمل من الموقع تلقائياً. إذا لم تكن Pages مفعّلة بعد، سيتجاوز النشر دون اعتبار الفحص فاشلاً.

العنوان الافتراضي المتوقع للموقع:
`https://anasgdxj.github.io/Eternal-Light-/`

## الشاشات الذكية

- Android TV وGoogle TV يستخدمان ملف Android APK نفسه مع مدخل تشغيل مستقل من قائمة التلفاز.
- Samsung Tizen وLG webOS يمكنهما فتح `https://anasgdxj.github.io/Eternal-Light-/tv/` من متصفح التلفاز. تتضمن الصفحة قارئ المصحف، أذكار الصباح والمساء، وتلاوة صوتية من EveryAyah مع التنقل بالريموت. الصفحة ليست حزمة متجر Tizen أو webOS؛ تجهيز الحزم وتوقيعها ونشرها يتطلب أدوات المطور الرسمية لكل منصة.
- نسخة المتصفح تتضمن نص المصحف العثماني وبيانات السور من Tanzil، وتتحقق آلياً من وجود 114 سورة و6,236 آية. يجري تخزين ملفات الصفحة محلياً بعد أول تحميل عندما يدعم المتصفح Service Worker.

## التنزيل

يعرض الموقع أحدث إصدار منشور مع ملف APK إن وُجد. ويستخدم رابطاً ثابتاً لأحدث إصدار Android/Google TV، بينما يفتح Samsung وLG تجربة الشاشة من المتصفح إلى أن تتوافر حزم مستقلة موقعة لكل نظام. ما دام لا توجد صفحة GitHub Release منشورة، يبحث عن آخر تشغيل ناجح لسير عمل **Android Release** ويتحقق من وجود الأثر `noor-al-abad-release-apk` قبل عرض رابط صفحة البناء.

ملفات Actions Artifacts مؤقتة وتنتهي صلاحيتها وفق مدة الاحتفاظ المضبوطة في سير العمل. يظل الموقع موجهاً إلى صفحة الإصدارات/البناء عند عدم العثور على ملف صالح.

## مصدر معلومات التطبيق

تمت مطابقة الاسم والمزايا والإصدار والحد الأدنى لنظام Android مع ملفات المشروع الحالية. تعرض الصفحة الرئيسية صورًا محفوظة في المستودع لشاشتي الختمة والمواقيت والقبلة، بدل رسم هاتف توضيحي مصنوع بـ HTML/CSS.

## أنصت — الهوية التحريرية للصفحة الرئيسية

تعتمد الصفحة الرئيسية الحالية على هوية أنصت التحريرية: الحبر الدافئ والعاجي والنحاس المعتّق، مع Amiri للعناوين وIBM Plex Sans Arabic للنصوص. لقطات الهاتف في الصفحة مأخوذة من شاشات التطبيق الفعلية الموجودة في المستودع؛ ولا تُعرض إحصاءات أو تقييمات غير موثقة. تبقى صفحات الأدوات والخصوصية والتلفاز ووظائف API خارج نطاق إعادة تصميم الصفحة الرئيسية.

**النشر:** راجع معاينة فرع التصميم قبل أي اعتماد. مشروع Cloudflare الإنتاجي يعتمد Direct Upload ويحتوي Pages Functions وارتباط D1؛ لا تنشر مجلد `website` كأصول ثابتة منفردة على الإنتاج، لأن ذلك قد يفصل الواجهة عن وظائف الموقع وقاعدة بياناته.


## Sakina migration staging

This branch is the review-only Sakina rebrand of the existing Noor website and admin workspace. It keeps the existing page structure and tools while changing the visible identity to Sakina.

- Cloudflare preview project: `noor-alabad-preview`.
- Production project remains `noor-alabad` and is not deployed from this branch.
- The admin dashboard source remains in `../dashboard/`; production admin publishing remains restricted to pushes to `main`.
- Preview Pages `SITE_DB` is bound to the Sakina staging database `sakina-platform`; the production Pages project remains bound to `noor-alabad-public-site`.
- Keep the existing Firebase project and API origins until the Sakina membership/payment migration has passed its acceptance checks.
