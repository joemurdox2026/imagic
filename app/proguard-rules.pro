# Imagic ProGuard / R8 Rules
# Remove debug/verbose/info logging in release builds to prevent sensitive info leakage.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep OkHttp classes and annotations
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature
-keepattributes *Annotation*

# Keep AndroidX Security Crypto / Tink classes used by EncryptedSharedPreferences
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Keep CameraX internals
-keep class androidx.camera.** { *; }

# Preserve line numbers for sanitized crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
