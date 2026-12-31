# Keep enum names and valueOf/values used by DataStore, JSON backup/restore, and SettingsRoute history
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.ui.screens.settings.SettingsRoute {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# Keep Room database implementations (entities/DAOs still allow R8 shrinking of unused helpers)
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}

# Keep ViewModel factory constructor invoked by AndroidX ViewModelProvider
-keepclassmembers class com.example.ui.viewmodel.AlHatefViewModel {
    public <init>(android.app.Application);
}

# Strip verbose/debug/info log calls in release builds while preserving warnings/errors
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Collapse obfuscated package names to shrink DEX string pool
-repackageclasses ''

# Preserve line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
