# ANASQOR — أَنْسَقُور | لوحة الإدارة المستقلة

لوحة الإدارة مشروع Cloudflare Pages مستقل، وليست جزءاً من موقع التطبيق العام. لا يوجد رابط إليها في الموقع العام، كما أن المسار القديم `/admin/` محجوب على موقع التطبيق.

## 1. بنية النشر

- المستودع: `anasgdxj/Eternal-Light-` (خاص).
- مجلد لوحة الإدارة: `dashboard/`.
- مشروع Cloudflare Pages المستقل: `noor-alabad-admin`.
- مجلد البناء (Root directory): `/dashboard`.
- أمر البناء: اتركه فارغاً.
- مجلد المخرجات: `.`.
- الفرع الإنتاجي: `main`.
- نطاق اللوحة المقترح: `noor-alabad-admin.pages.dev` أو نطاق فرعي خاص.

لا تغيّر مشروع الموقع العام `noor-alabad`؛ يظل مجلد النشر الخاص به `website` فقط.

## 2. Firebase

تستخدم اللوحة إعداد Firebase Web العام نفسه الموجود في `dashboard/firebase-config.js`. هذا الإعداد ليس مفتاحاً سرياً. لا تضع Service Account JSON أو مفاتيح خاصة أو كلمات مرور في المستودع.

في Firebase Authentication:
- فعّل Email/Password للمدير.
- أنشئ حساب المدير.
- انسخ UID.
- في Firestore أنشئ `admins/{UID}` مع `enabled: true` و`role: "owner"`.

قواعد Firestore تمنع قراءة بيانات التثبيت والأحداث إلا لحساب مدير مفعل.

## 3. الخدمات المطلوبة

- Firestore Database.
- Firebase Authentication.
- Google Analytics.
- Crashlytics في تطبيق Android.

نشر قواعد Firestore من جذر المستودع:

```bash
npm install --global firebase-tools
firebase login
firebase use --add
firebase deploy --only firestore:rules
```

## 4. ما تعرضه اللوحة

- إجمالي التثبيتات المسجلة.
- الأجهزة النشطة خلال 7 و30 يوماً.
- أحداث استخدام أقسام التطبيق.
- توزيع إصدارات التطبيق.
- آخر الأجهزة التي أرسلت heartbeat.
- روابط مباشرة إلى Firebase Analytics وCrashlytics.

لا يمكن إثبات إزالة التطبيق فورياً عند التوزيع بملف APK مباشر؛ لذلك يعرض النظام الجهاز غير النشط ولا يصفه بأنه أزيل.

## 5. الخصوصية

تُرسل معرّفات تثبيت عشوائية وبيانات تقنية عامة وأوقات النشاط وأسماء الميزات فقط عند موافقة المستخدم على التشخيص الاختياري. لا تُرسل أسماء أو أرقام هواتف أو مواقع دقيقة أو محتوى القرآن أو عمليات البحث أو اليوميات الشخصية.
