# Preserve generic signatures, annotations, and inner class metadata for Gson & Room
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses,EnclosingMethod

# Gson TypeToken and SerializedName fields
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep Room entities & Gson JSON models (assets/sins_am.json, EncryptedVaultStore, SecurityManager, CustomReminder, AppUpdateInfo)
-keep class com.example.nisehaplanner.data.local.entity.** { *; }
-keep class com.example.nisehaplanner.data.security.** { *; }
-keep class com.example.nisehaplanner.data.update.** { *; }
-keep class com.example.nisehaplanner.data.preferences.CustomReminder { *; }

# Keep Room Database subclass
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep WorkManager worker constructors instantiated via reflection
-keep class com.example.nisehaplanner.worker.ReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.nisehaplanner.worker.UpdateCheckWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
