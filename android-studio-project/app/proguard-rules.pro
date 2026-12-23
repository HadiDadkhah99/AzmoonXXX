# Keep Gson and JavascriptInterface models
-keepclassmembers class com.foc.exam.driver.model.** { *; }
-keepclassmembers class com.foc.exam.driver.ui.fragment.GameWebViewFragment$AndroidBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.foc.exam.driver.api.model.** { *; }
-keep class com.foc.exam.driver.api.GsonService.** { *; }