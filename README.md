# الهاتف (Al-Hatef)

تطبيق اتصال وإدارة مكالمات عربي (RTL) مبني بـ Kotlin وJetpack Compose وMaterial Design 3، مع قاعدة بيانات Room محلية، وتشفير النسخ الاحتياطي AES-256-GCM، ودعم معمارية `arm64-v8a`.

## المتطلبات التقنية
- Android Gradle Plugin: `9.1.1`
- Gradle Wrapper: `9.9.4`
- JDK: `21`
- Kotlin: `2.4.21` / KSP: `2.3.14`
- `applicationId`: `com.aistudio.alhatef.smnkqz`
- `namespace`: `com.example`
- المعمارية المستهدفة: `arm64-v8a`

## البناء والاختبار محلياً
```bash
./gradlew :app:testDebugUnitTest --no-daemon
VERSION_CODE=101 VERSION_NAME=1.0.1 ./gradlew :app:assembleDebug --no-daemon
```

## آلية التوقيع الثابت في GitHub Actions
يعتمد `.github/workflows/android-apk.yml` على السكربت `.github/scripts/prepare-debug-keystore.sh` لضمان تثبيت كل نسخة فوق السابقة دون حذف البيانات، بالترتيب الحتمي التالي:
1. سر GitHub Secret باسم `DEBUG_KEYSTORE_BASE64` (مع إزالة المسافات قبل `base64 -d`).
2. ملف `debug.keystore.base64` في جذر المستودع إن وُجد.
3. استعادة `.ci-cache/debug.keystore` عبر `actions/cache/restore@v5` بمفتاح ثابت `alhatef-debug-keystore-v1`.
4. التوليد مرة واحدة عند الغياب (`keytool -genkeypair` بصيغة PKCS12 ومفتاح RSA 2048 وصلاحية 10000 يوم) مع الحفظ الفوري عبر `actions/cache/save@v5` عندما يكون `save_cache == 'true'`.

تعمل مهمة مجدولة مستقلة (`keep-keystore-cache` كل 5 أيام) على تنفيذ `actions/cache/restore@v5` فقط لتجديد الكاش قبل انتهاء صلاحيته.

### تنويهات مهمة عن التوقيع والكاش
- يتوقف تشغيل الجدولة التلقائية على GitHub بعد 60 يوماً من عدم النشاط في المستودع، كما قد يُحذف الكاش عند امتلاء حصة `10 GB`.
- إضافة سر `DEBUG_KEYSTORE_BASE64` هي الضمان الدائم الوحيد لاستمرار نفس التوقيع عبر الزمن وتعدّد الأجهزة أو الاستنساخ.
- إذا كانت هناك نسخة قديمة مثبّتة بتوقيع مختلف على الهاتف، يجب نسخ البيانات احتياطياً ثم حذفها مرة واحدة فقط قبل تثبيت النسخة الجديدة.
- يُمنع وضع أي أسرار أو قيم Base64 خام داخل الكود أو `README.md`.

## التوثيق والقواعد
- القواعد الدائمة: راجع `AGENTS.md`.
- سجل التغييرات: راجع `CHANGELOG.md`.
