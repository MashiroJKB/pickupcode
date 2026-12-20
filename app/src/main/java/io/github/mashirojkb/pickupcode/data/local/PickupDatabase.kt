package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [PickupItemEntity::class],
    version = 1,
    exportSchema = true
)
abstract class PickupDatabase : RoomDatabase() {

    abstract fun pickupDao(): PickupDao

    companion object {
        private const val DATABASE_NAME = "pickup_code_local.db"

        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: PickupDatabase? = null

        fun getInstance(context: Context): PickupDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PickupDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
