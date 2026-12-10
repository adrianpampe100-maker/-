package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ReminderEntity::class,
        TodoListEntity::class,
        TodoItemEntity::class,
        BirthdayEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NapomniDatabase : RoomDatabase() {
    abstract fun napomniDao(): NapomniDao

    companion object {
        @Volatile
        private var INSTANCE: NapomniDatabase? = null

        fun getInstance(context: Context): NapomniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NapomniDatabase::class.java,
                    "napomni.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
