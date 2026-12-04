# Keep Gson and JavascriptInterface models
-keepclassmembers class com.foc.exam.driver.model.** { *; }
-keepclassmembers class com.foc.exam.driver.ui.fragment.GameWebViewFragment$AndroidBridge {
    @android.webkit.JavascriptInterface <methods>;
}
