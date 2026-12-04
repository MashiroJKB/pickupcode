# Keep Room entities, DAOs, and constructors
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.github.mashirojkb.pickupcode.data.** { *; }
-dontwarn androidx.room.paging.**
