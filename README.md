# خدعة

تطبيق أندرويد صغير بواجهة **Material You**، بالعربي المصري وبس.

سجّل صوتك، اسمعه، أو اسمعه بالعكس.

<img src="screenshots/home.png" alt="لقطة من تطبيق خدعة" width="320" />

## المميزات

- **سجّل**: اضغط على الزرار عشان تبدأ التسجيل، واضغط تاني عشان توقف.
- **اسمع**: يشغّل اللي سجلته.
- **اسمع العكس**: يشغّل نفس التسجيل من الآخر للأول.
- ألوان ديناميكية Material You بتتماشى مع خلفية الموبايل (أندرويد 12 وأحدث).
- واجهة عربي RTL بالكامل، بخط Tajawal.
- أيقونة مايك، وأيقونة متوافقة مع الثيمات (Monochrome).
- التسجيل بيتحفظ في الذاكرة طول ما التطبيق شغال، ومش بيتبعت لأي مكان.

## التحميل

نزّل أحدث نسخة من صفحة [Releases](https://github.com/HMZsuper18/khod3a/releases/latest).

اسم الملف: `Khod3a-1.0.1.apk`

## المتطلبات

- أندرويد 7.0 (API 24) أو أحدث.
- مايك في الجهاز.
- إذن التسجيل (التطبيق بيطلبه أول مرة).

## البناء من المصدر

محتاج Java 17+ و Android SDK.

```bash
./gradlew :app:assembleRelease
```

ملف الـ APK هيتولّد في:

```text
app/build/outputs/apk/release/app-release.apk
```

## التقنيات

- Kotlin
- Jetpack Compose
- Material 3 / Material You
- `AudioRecord` للتسجيل و `AudioTrack` للتشغيل والعكس
- Gradle + Android Gradle Plugin

## الخط

التطبيق بيستخدم خط [Tajawal](https://fonts.google.com/specimen/Tajawal) من Google Fonts.

الخط مرخّص تحت SIL Open Font License 1.1. نص الترخيص موجود في [licenses/Tajawal-OFL.txt](licenses/Tajawal-OFL.txt).

## الإذن

التطبيق بيستخدم `RECORD_AUDIO` عشان يسجّل الصوت فقط. مفيش إنترنت ولا تحليلات ولا إرسال بيانات.
