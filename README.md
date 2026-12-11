# ومضة · Wamda

**ومضة** تطبيق أندرويد بيخلّي فلاش الكاميرا يومض لما يجيلك اتصال أو إشعار، بالنمط اللي تختاره.

**Wamda** is an Android app that blinks the camera flash when a call or notification arrives, in the pattern you choose.

---

## بالعربي

### بيعمل إيه
- **الكشاف:** دايرة في نص الشاشة، دوسة تنوّر ودوسة تطفي، وحواليها حلقة تسحب عليها عشان تغيّر الشدة (لو الموبايل بيسمح). ويطفي لوحده بعد 10 دقايق (اختياري).
- **الوميض:** نمط للاتصال ونمط للإشعارات. نمط **آبل** ثابت زي أجهزة آيفون الجديدة ومحدش يقدر يعدّله، و٧ أنماط جاهزة (نبضة، نبضتين، تلاتة، SOS، سريع زي الآيفون، متسارع، إيقاعك)، وتسجيل إيقاع بإيدك، وضبط المدد والتكرار وقوة الإضاءة، وزرار «جرّب» بيشغّل الفلاش الحقيقي.
- **التطبيقات:** تختار التطبيقات اللي تشغّل الفلاش، ولكل تطبيق نمطه. مكالمات واتساب وغيره بتعتبر اتصال.
- **الإعدادات:** يومض في رنين / هزاز / صامت، ساعات الهدوء، ما يومضش وانت بتستخدم الموبايل، يقف لما البطارية تقل، اهتزاز خفيف مع اللمس، وحالة كل الصلاحيات.
- **عن التطبيق:** كارت المطوّر mo3gza39 بيفتح صفحته على GitHub.
- كل حاجة على الموبايل بس. مفيش حسابات ولا إنترنت.

### إزاي تبنيه
محتاج Android SDK (منصة 36) و JDK 17 أو أحدث:
```
./gradlew assembleDebug
```
النسخة الموقّعة:
```
WAMDA_KEYSTORE=/path/wamda-release.jks WAMDA_KS_PASS=... ./gradlew assembleRelease
```
الاختبارات وصور الشاشات:
```
./gradlew testDebugUnitTest          # منطق الأنماط
./gradlew recordPaparazziDebug       # صور كل الشاشات في app/src/test/snapshots/images
```

### الملفات
| المكان | فيه إيه |
|---|---|
| `core/Pattern.kt` | الأنماط وتوقيتاتها |
| `core/Torch.kt` | التحكم في الفلاش ومشغّل الوميض |
| `core/Gate.kt` | الشروط (الوضع، ساعات الهدوء، الشاشة، البطارية) |
| `core/Store.kt` | حفظ الإعدادات على الموبايل |
| `service/AlertListener.kt` | قراءة الإشعارات والمكالمات |
| `ui/` | الشاشات والمكونات (المفتاح، السلايدر، شريط التنقل الزجاجي) |

---

## English

### What it does
- **Flashlight:** one big circle; tap to turn on or off. Drag around the ring to change brightness (where the phone allows it). Optional auto-off after 10 minutes.
- **Blink:** separate patterns for calls and notifications. A fixed **Apple** pattern that matches newer iPhones and cannot be changed, plus seven presets (Pulse, Double, Triple, SOS, Strobe as on iPhone, Speed-up, Your rhythm), record your own rhythm by tapping, tune timings, repeats and brightness, and try it with the real flash.
- **Apps:** pick which apps flash the light, each with its own pattern. Calls from WhatsApp and similar apps count as calls.
- **Settings:** ring / vibrate / silent, quiet hours, skip while you are using the phone, stop on low battery, haptics, and the status of every permission.
- **About:** the developer card for mo3gza39 opens their GitHub profile.
- Everything stays on the phone. No accounts, no network.

### Build
Needs the Android SDK (platform 36) and JDK 17 or newer:
```
./gradlew assembleDebug
```
Signed release:
```
WAMDA_KEYSTORE=/path/wamda-release.jks WAMDA_KS_PASS=... ./gradlew assembleRelease
```
Tests and screenshots:
```
./gradlew testDebugUnitTest          # pattern logic
./gradlew recordPaparazziDebug       # every screen, in app/src/test/snapshots/images
```

### Structure
| Path | Contents |
|---|---|
| `core/Pattern.kt` | Patterns and timings |
| `core/Torch.kt` | Flash control and the blink player |
| `core/Gate.kt` | Conditions (mode, quiet hours, screen, battery) |
| `core/Store.kt` | On-device settings |
| `service/AlertListener.kt` | Notification and call listening |
| `ui/` | Screens and components (switch, slider, glass tab bar) |

Stack: Kotlin, Jetpack Compose, Haze (glass blur). Min Android 8.0, target Android 16.
