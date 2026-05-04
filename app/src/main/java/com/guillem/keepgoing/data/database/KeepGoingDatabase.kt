package com.guillem.keepgoing.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.guillem.keepgoing.data.dao.HabitDao
import com.guillem.keepgoing.data.entity.Habit
import com.guillem.keepgoing.data.entity.HabitCompletion

@Database(
    entities = [Habit::class, HabitCompletion::class],
    version = 1,
    exportSchema = false
)
abstract class KeepGoingDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: KeepGoingDatabase? = null

        fun getDatabase(context: Context): KeepGoingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KeepGoingDatabase::class.java,
                    "keepgoing_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}