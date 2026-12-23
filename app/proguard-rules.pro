# PERSONAL PRO — Google Play Store Release ProGuard / R8 Rules

# Keep WebView @JavascriptInterface bridge methods intact
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*

# Keep Firestore & Serialization data models so reflective mapping never breaks in release AAB
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep Kotlin Metadata & Line Numbers for Play Console crash symbolication
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Alarm BroadcastReceiver invoked by Android OS
-keep class com.example.util.TrainingUnlockAlarmReceiver { *; }
