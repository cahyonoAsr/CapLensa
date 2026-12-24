# CapLensa Advanced R8 / ProGuard optimization & obfuscation rules

# Aggressive optimization, cross-package inlining, and flat class repackaging
-allowaccessmodification
-repackageclasses ''
-obfuscationdictionary r8-dictionary.txt
-classobfuscationdictionary r8-dictionary.txt
-packageobfuscationdictionary r8-dictionary.txt

# Strip verbose/debug/info/warn logs from release bytecode (keep Log.e for critical faults)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Preserve line numbers for crash retracing with mapping.txt without leaking source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep explicit @Keep annotations and Firestore deserialized data models
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.model.UserAccount { *; }
-keep class com.example.model.UserAccessStatus { *; }

# Keep enum constant names & lookup methods for DataStore persistence (enumValueOf / .name)
-keep enum com.example.model.** {
    public static final **[] $VALUES;
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static final <fields>;
}

# Keep Coroutines volatile field updater safety
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Rely on AAR consumer rules for CameraX, Firebase, Credential Manager & Google ID.
# Guard only runtime API 28+ HeifWriter warnings and optional annotations.
-dontwarn androidx.heifwriter.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn sun.misc.Unsafe
