package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [HighScore::class, UserProfile::class], version = 1, exportSchema = false)
abstract class SkyRunnerDatabase : RoomDatabase() {
    abstract fun skyRunnerDao(): SkyRunnerDao

    companion object {
        @Volatile
        private var INSTANCE: SkyRunnerDatabase? = null

        fun getDatabase(context: Context): SkyRunnerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SkyRunnerDatabase::class.java,
                    "sky_runner_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
