# ProGuard / R8 rules for MORNINGOS
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.morningos.app.data.local.** { *; }
-keep class com.morningos.app.data.prefs.** { *; }
-keep enum com.morningos.app.ui.theme.** { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
