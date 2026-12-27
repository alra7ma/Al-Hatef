# Keep enum names and valueOf/values used by DataStore and JSON backup/restore
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# Preserve line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
