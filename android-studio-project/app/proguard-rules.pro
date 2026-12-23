# General attributes for reflection, generics (Gson TypeToken), annotations, and stack traces
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod,InnerClasses
-keepattributes Exceptions,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Gson and JavascriptInterface models
-keep class com.foc.exam.driver.model.** { *; }
-keepclassmembers class com.foc.exam.driver.model.** { *; }
-keep class com.foc.exam.driver.data.MistakeRepository$SavedMistakeRecord { *; }
-keep class com.foc.exam.driver.ui.fragment.GameWebViewFragment$AndroidBridge { *; }
-keepclassmembers class com.foc.exam.driver.ui.fragment.GameWebViewFragment$AndroidBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.foc.exam.driver.api.model.** { *; }
-keep class com.foc.exam.driver.api.GsonService { *; }
-keep class com.foc.exam.driver.api.GsonService.** { *; }

# Gson (2.15.0)
-keep class com.google.gson.annotations.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.Expose <fields>;
}
-dontwarn com.google.gson.**

# EventBus (3.3.1)
-keepclassmembers class * {
    @org.greenrobot.eventbus.Subscribe <methods>;
}
-keep enum org.greenrobot.eventbus.ThreadMode { *; }
-keepclassmembers class * extends org.greenrobot.eventbus.util.ThrowableFailureEvent {
    <init>(java.lang.Throwable);
}
-dontwarn org.greenrobot.eventbus.**

# Myket In-App Billing (2.3) & AIDL
-keep class ir.myket.billingclient.** { *; }
-keep class com.android.vending.billing.** { *; }
-keep interface com.android.vending.billing.** { *; }
-dontwarn ir.myket.billingclient.**

# Volley (1.2.1)
-dontwarn org.apache.http.**
-dontwarn android.net.http.**
-dontwarn com.android.volley.**

# Lottie (2.8.0)
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**

# Android-SpinKit (1.4.0)
-keep class com.github.ybq.android.spinkit.** { *; }
-dontwarn com.github.ybq.android.spinkit.**

# PersianDate (1.7.1)
-keep class saman.zamani.persiandate.** { *; }
-dontwarn saman.zamani.persiandate.**

# Keep BindingAdapter methods and Bindable getters safely
-keepclassmembers class com.foc.exam.driver.ui.BindingAdapters {
    @androidx.databinding.BindingAdapter <methods>;
}
-keepclassmembers class * extends androidx.databinding.BaseObservable {
    @androidx.databinding.Bindable <methods>;
}