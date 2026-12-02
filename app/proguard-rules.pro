# FluentPath ProGuard / R8 Keep Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Firebase, Firestore POJOs, Kotlin Data Classes & JSON DTOs
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** {
    public *;
}
-keep class com.example.data.FirestoreModels** { *; }
-keep class com.example.data.UserProgress { *; }
-keep class com.example.data.WordBookmark { *; }
-keep class com.example.data.WritingEntry { *; }

# Room Entities, DAOs, and Databases (room + local packs)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.room.** { *; }
-keep class com.example.data.local.** { *; }

# Kotlinx Serialization Runtime & Serializers
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}

# WebView JavascriptInterface bridge (Custom AI Feature Runner)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Firebase AI Logic & Google Identity / Credentials
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn org.bouncycastle.**

# ML Kit Text Recognition & On-Device Translation
-keep class com.google.mlkit.** { *; }
-keepclassmembers class * extends com.google.mlkit.vision.text.TextRecognizer { *; }
-dontwarn com.google.mlkit.**

# CameraX
-keep class androidx.camera.** { *; }

# Jetpack Glance AppWidget
-keep class androidx.glance.** { *; }
-keep class com.example.widget.** { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
