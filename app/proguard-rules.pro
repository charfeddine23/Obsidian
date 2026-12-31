# Obsidian / StrikePulse ProGuard & R8 Keep Rules

# Preserve line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated classes and members (CloudModels, Firebase models)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firestore & Firebase Serialization Models
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }

# Room Database Entities, DAOs, and TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Jetpack Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# MapLibre Native & Annotations
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# Workflow, Profile, Flame & Cloud State Models
-keep class com.example.data.workflow.** { *; }
-keep class com.example.data.profile.** { *; }
-keep class com.example.data.flame.** { *; }
-keep class com.example.data.local.** { *; }

# Firebase Auth & ZXing QR Codec
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.zxing.** { *; }
-dontwarn com.google.errorprone.annotations.**
