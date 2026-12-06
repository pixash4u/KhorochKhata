# R8 / ProGuard rules for KhorochKhata

# Keep line numbers for crash diagnostics while obfuscating
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room & SQLite
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Google Play Services Auth / Credential Manager
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.concurrent.**

# Biometric
-keep class androidx.biometric.** { *; }

# FileProvider for PDF share & open
-keep class androidx.core.content.FileProvider { *; }

# WorkManager
-keep class * extends androidx.work.ListenableWorker {
  public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
  public <init>(android.content.Context, androidx.work.WorkerParameters);
}

