package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SolveRecordEntity::class, LessonProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RubikDatabase : RoomDatabase() {
    abstract fun solveRecordDao(): SolveRecordDao
    abstract fun lessonProgressDao(): LessonProgressDao

    companion object {
        @Volatile
        private var INSTANCE: RubikDatabase? = null

        fun getInstance(context: Context): RubikDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RubikDatabase::class.java,
                    "rubik_master_3d.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
