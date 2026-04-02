# =============================
# WebView 保护
# =============================
# 保护所有 WebView 相关类
-keep class android.webkit.** { *; }
-keep class android.webkit.WebView { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*
-keepattributes JavascriptInterface

# =============================
# Kotlin 保护
# =============================
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}

# =============================
# AndroidX 保护
# =============================
-keep class androidx.** { *; }
-dontwarn androidx.**

# =============================
# OkHttp 保护（已引入但未直接使用）
# =============================
-dontwarn com.squareup.okhttp3.**
-dontwarn okio.**
