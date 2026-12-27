# Keep enum names and valueOf/values used by DataStore and JSON backup/restore
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# Keep Telecom call subsystem (InCallService, InCallActivity, Screening, CallManager, Notification actions)
-keep class com.example.call.** { *; }

# Keep system receivers, SMS/WAP/Headless services, widgets, quick tile, reminders, and prayer mode
-keep class com.example.system.** { *; }

# Keep Room database, DAOs, and entities
-keep class com.example.data.local.** { *; }

# Keep application, main activity, and ViewModel factory constructor
-keep class com.example.AlHatefApp { *; }
-keep class com.example.MainActivity { *; }
-keepclassmembers class com.example.ui.viewmodel.AlHatefViewModel {
    public <init>(android.app.Application);
}

# Preserve line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
