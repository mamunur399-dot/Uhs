# Code shrinking & obfuscation hardening for Uttargram School
-repackageclasses 'o'
-allowaccessmodification

# Strip debug Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# Keep Firestore & @Keep model classes
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class com.example.data.** { *; }

# Keep native Parcelable / ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
