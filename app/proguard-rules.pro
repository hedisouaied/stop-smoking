# Compose, Room, DataStore and kotlinx.serialization ship their own consumer rules.
# Strip every log call from release builds: nothing about the user's activity may reach Logcat.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
