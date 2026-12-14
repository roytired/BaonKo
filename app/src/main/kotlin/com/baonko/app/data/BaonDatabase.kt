package com.baonko.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Main Room database stored offline on the device as "baonko.db".
 */
@Database(
    entities = [BaonEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BaonDatabase : RoomDatabase() {

    abstract fun baonEntryDao(): BaonEntryDao

    companion object {
        @Volatile
        private var INSTANCE: BaonDatabase? = null

        fun getInstance(context: Context): BaonDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BaonDatabase::class.java,
                    "baonko.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
