# حسابات البئر والمكينة

## الفتح والتشغيل
1. ثبّت Android Studio (Koala أو أحدث) — يتضمن JDK 17.
2. File > Open ثم اختر مجلد WellAccounts. اترك Android Studio يزامن Gradle (يحتاج إنترنت أول مرة فقط لتنزيل المكتبات).
3. (ملف Gradle Wrapper jar غير مضمّن؛ Android Studio ينشئه تلقائياً أو يستخدم نسخته.)

## إخراج ملف APK
- للتجربة: Build > Build Bundle(s) / APK(s) > Build APK(s) ← app/build/outputs/apk/debug/app-debug.apk
- انقل الملف للهاتف وثبّته (فعّل «التثبيت من مصادر غير معروفة»).
- أو وصّل الهاتف (تصحيح USB) واضغط Run.
- للنسخة النهائية الموقّعة: Build > Generate Signed Bundle / APK > APK، وأنشئ keystore واحفظه جيداً.

## ملاحظات
- minSdk 26 (Android 8.0) — يعمل على Galaxy S9.
- قاعدة البيانات مشفرة (SQLCipher) ومفتاحها والـ PIN في EncryptedSharedPreferences.
- المؤقت يستخدم SystemClock.elapsedRealtime + عدّاد الإقلاع؛ بعد إعادة تشغيل الجهاز يُحسب الوقت بالساعة العادية كتقدير احتياطي.
- شقاء العامل في جدول wages ومنفصل تماماً عن irrigations/payments.
