# صلوات الفتوحات على نبينا سيد السادات — مشروع Android Studio

اسم الحزمة: `com.salawat.reminder`
الإصدار: versionCode 101 / versionName 1.18

## آخر تعديل: العدّاد المشترك (الإصدار 1.18، versionCode 101)

الضغطات بقت بتتجمع على الموبايل وتتبعت لعدّاد Cloudflare، والعدّاد بيجمع ضغطات التطبيق وضغطات صفحة الموقع مع بعض.

**اللي اتغير:**
- كل ضغطة «حسنا» على كارت الصلاة = صلاة واحدة في «جامع الصلوات على سيد السادات ﷺ».
- كل ضغطة في المسبحة (الصفحة أو المسبحة العايمة) بتتحسب على الذكر اللي واقف عليه: الصلاة على النبي ← صلوات، سبحان الله ← سبحان، الحمد لله ← الحمد، لا إله إلا الله ← التهليل، الله أكبر ← التكبير. أي ذكر تاني (زي الاستغفار) بيتعدّ محليًا زي ما هو ومش بيتبعت للعدّاد المشترك.
- الأرقام نفسها مش بتتعرض جوه التطبيق: المجموع المشترك بيتعرض على صفحة «مسبحة الخيرات» في الموقع بس.
- الضغطات بتتجمع وتتبعت دفعة واحدة كل ٢٠ ثانية، وكمان لما تسيب الصفحة أو التطبيق يروح للخلفية. لو النت قطع، الضغطات بتفضل متخزنة على الموبايل وتتبعت أول ما الشبكة ترجع، ومفيش أي رسالة خطأ بتظهر للمستخدم.

**العنوان المستخدم:** `https://mosbaha-counter.ka20202014.workers.dev` (‏`POST /add` بس؛ قراءة الأرقام `GET /totals` بتحصل في صفحة الموقع)

**الملفات:**
| الملف | الحالة |
|---|---|
| `app/src/main/java/com/salawat/reminder/Counter.java` | جديد |
| `app/src/main/java/com/salawat/reminder/MainActivity.java` | متغير |
| `app/src/main/java/com/salawat/reminder/TasbihService.java` | متغير |
| `app/src/main/assets/index.html` | متغير |
| `app/build.gradle.kts` | متغير (versionCode 101 / versionName 1.18) |
| `README.md` | متغير |

المشروع اتأكد إنه بيتبني (aapt2 + javac + R8 + d8) بعد التعديل ده.

## المتطلبات
- Android Studio (أي إصدار حديث، يفضل Iguana 2023.2.1 أو أحدث) ومعاه JDK 17.
- المشروع فيه Gradle wrapper جاهز (Gradle 8.7) و AGP 8.5.2، مش محتاج تنزّل Gradle بنفسك.

## فتح المشروع
1. افتح Android Studio → File → Open → اختار مجلد المشروع (اللي فيه `settings.gradle.kts`).
2. استنى Gradle Sync يخلص. لو طلب SDK: Tools → SDK Manager → نزّل Android 14 (API 34) و Build-Tools 34.0.0.
3. مفيش أي ملفات خاصة بجهاز معيّن جوه المشروع، وملف `local.properties` بيتعمل لوحده على جهازك.

## إعدادات المشروع
| الإعداد | القيمة |
|---|---|
| compileSdk | 34 |
| minSdk | 26 (أندرويد 8.0) |
| targetSdk | 34 |
| Java | 11 |
| اسم الحزمة | com.salawat.reminder |

## بناء نسخة للتجربة (debug)
من الطرفية جوه مجلد المشروع:
```
./gradlew assembleDebug
```
الملف يطلع في `app/build/outputs/apk/debug/app-debug.apk` وبيتوقّع بمفتاح debug العادي، ينفع للتجربة على موبايلك بس مش للنشر.
أو من Android Studio: Run ▶.

## عمل مفتاح توقيع خاص بيك
من الطرفية (مرة واحدة بس، واحتفظ بالملف وكلمة السر في مكان آمن — لو ضاع المفتاح مش هتقدر تحدّث التطبيق على أجهزة الناس):
```
keytool -genkeypair -v -keystore salawat.keystore -alias salawat \
  -keyalg RSA -keysize 2048 -validity 10000
```
هيسألك عن كلمة سر وعن اسمك، وده كل حاجة.

## بناء نسخة release موقّعة
المشروع بيقرأ بيانات التوقيع من متغيرات البيئة (ومفيش أي كلمة سر مخزّنة جوه المشروع):
```
export SALAWAT_KEYSTORE=/path/to/salawat.keystore
export SALAWAT_KEYSTORE_PASSWORD=كلمة_السر
export SALAWAT_KEY_ALIAS=salawat
export SALAWAT_KEY_PASSWORD=كلمة_السر
./gradlew assembleRelease
```
الملف يطلع في `app/build/outputs/apk/release/` وبيقدر يتركب فوق أي نسخة قديمة موقّعة بنفس المفتاح.
بديل من غير طرفية: Android Studio → Build → Generate Signed Bundle / APK → APK → اختار مفتاحك.

## ملاحظات مهمة
- ملفات الصوت في `app/src/main/res/raw` (الأذان والتسبيح والاستجابة) متغيّرش محتواها.
- الواجهة كلها في `app/src/main/assets/index.html`، ومعاها `fonts/` و `tasbih/` و `snd/`.
- كل بناء جديد لازم يزوّد `versionCode` في `app/build.gradle.kts` بواحد على الأقل.
- المشروع فيه `isMinifyEnabled = true` (تصغير الكود بـ R8). النسخ اللي اتبنت قبل كده كانت من غير R8؛ لو عايز ناتج مطابق تمامًا خليها `false`.
- `legacy/` فيه طريقة البناء القديمة (aapt2 + javac + D8) وملفات الويب القديمة، مش محتاجة عشان تبني من Android Studio.
