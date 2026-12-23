# CapLensa R8 / ProGuard optimization & keep rules

# Keep line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Keep Kotlin Metadata & Coroutines
-keep class kotlin.Metadata { *; }
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep Firestore data models & enums persisted in DataStore / Firestore
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.model.UserAccount { *; }
-keep class com.example.model.UserAccessStatus { *; }
-keepclassmembers enum com.example.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Firebase Auth & Firestore annotations / reflective classes
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }

# Keep AndroidX Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep CameraX & CameraX Extensions reflective implementations
-keep class androidx.camera.** { *; }
-keep interface androidx.camera.** { *; }

# Keep AndroidX HeifWriter (runtime API 28+ guarded)
-keep class androidx.heifwriter.** { *; }
-dontwarn androidx.heifwriter.**

# Suppress benign optional dependency warnings in R8 full mode
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn sun.misc.Unsafe
