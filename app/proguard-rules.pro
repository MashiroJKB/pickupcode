# Keep Room entities, DAOs, and constructors
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.github.mashirojkb.pickupcode.data.** { *; }
-keep class io.github.hzkitty.** { *; }
-keep class ai.onnxruntime.** { *; }
-keep class org.opencv.** { *; }
-keep class de.lighti.clipper.** { *; }
-dontwarn androidx.room.paging.**
-dontwarn io.github.hzkitty.**
-dontwarn ai.onnxruntime.**
-dontwarn org.opencv.**
-dontwarn de.lighti.clipper.**

# Strip verbose/debug/info logs in Release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
