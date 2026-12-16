# WorkManager persists the class name in its database across updates.
-keep class com.flipanddown.app.service.Reminder {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
# Preserve names serialized into session checkpoints and Room.
-keepclassmembers enum com.flipanddown.app.domain.** { *; }
