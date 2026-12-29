# BhashaVoice AI - Security ProGuard/R8 rules

# Obfuscate application code
-keep class com.bhashavoiceai.** { *; }
-keepnames class com.bhashavoiceai.** { *; }
-keepclassmembers class com.bhashavoiceai.** { *; }

# Keep native methods used by Whisper JNI
-keep class com.bhashavoiceai.asr.WhisperEngine {
    native <methods>;
}

# Keep Room entities and DAOs
-keep class androidx.room.** { *; }
-keepclassmembers class com.bhashavoiceai.data.local.** { *; }

# Keep Hilt
-keep class com.bhashavoiceai.di.** { *; }
-keep class dagger.hilt.** { *; }
-keepnames class * extends dagger.hilt.android.HiltAndroidApp
-keep class androidx.hilt.** { *; }

# Keep SecurityManager (encryption, root detection)
-keep class com.bhashavoiceai.security.SecurityManager { *; }

# Keep AndroidX Security Crypto
-keep class androidx.security.crypto.** { *; }

# Keep iText PDF
-keep class com.itextpdf.** { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Keep Whisper native library
-keep class org.bytedeco.javacpp.** { *; }

# Remove Log calls in release builds
-assumenosideeffects class android.util.Log {
    int v(java.lang.String, java.lang.String);
    int d(java.lang.String, java.lang.String);
    int i(java.lang.String, java.lang.String);
    int w(java.lang.String, java.lang.String);
    int e(java.lang.String, java.lang.String);
}

# Prevent removal of security-related classes
-keep class com.bhashavoiceai.security.* { *; }

# Keep native library names
-keepnames class * extends java.lang.System {
    static java.lang.String loadLibrary(java.lang.String);
    static void load(java.lang.String);
}
