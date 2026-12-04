# آیین‌ران — پروژه اندروید استودیو (Java + MVVM + BaseObservable + DataBinding + WebView)

این پوشه شامل سورس‌کد کامل پروژه **Android Studio** به زبان **Java** با معماری **MVVM** بر پایه `androidx.databinding.BaseObservable` و `DataBinding` است.

## ساختار معماری پروژه

- **بخش نیتیو اندروید (Java + XML DataBinding)**:
  - `MainActivity` + ۴ فرگمنت اصلی (`ExamFragment`, `GameFragment`, `CategoriesFragment`, `ProfileFragment`)
  - `MainObservableViewModel`, `QuizObservableViewModel`, `ResultsObservableViewModel` (همگی بر پایه `BaseObservable` و `@Bindable`)
  - `QuizActivity` و `ResultsActivity` با رسم نیتیو تابلوها (`SignCanvasView`) و نمودار تقاطع‌ها (`JunctionDiagramView`)
  - `QuestionRepository` (خواندن ۳۱۰ سوال استاندارد از `assets/questions_db.json`) و `HistoryRepository` (`SharedPreferences` + `Gson`)
- **بخش بازی سه‌بعدی / دوبعدی (`WebView` + `assets/game/`)**:
  - کل باندل خروجی بازی (Three.js + موتور ۲بعدی + فونت‌های فارسی) در مسیر `app/src/main/assets/game/` قرار دارد.
  - `GameWebViewActivity` از `WebViewAssetLoader` روی دامنه امن داخلی `https://appassets.androidplatform.net/assets/game/index.html` استفاده می‌کند و از طریق `@JavascriptInterface` (`AndroidBridge`) نتیجه بازی را به `ResultsActivity` نیتیو منتقل می‌کند.

## نحوه اجرا در Android Studio

1. پوشه `android-studio-project` را در **Android Studio** (نسخه Hedgehog یا جدیدتر با JDK 17) باز کنید (`File > Open`).
2. منتظر همگام‌سازی Gradle بمانید (برای دانلود وابستگی‌های `androidx.*` و `gson` دسترسی اینترنت لازم است).
3. پروژه را روی شبیه‌ساز یا گوشی اندرویدی (Android 7.0 / API 24 به بالا) اجرا (`Run`) یا خروجی `APK` بگیرید.
