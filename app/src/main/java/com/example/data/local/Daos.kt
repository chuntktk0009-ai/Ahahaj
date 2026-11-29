package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SolveRecordDao {
    @Query("SELECT * FROM solve_records ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<SolveRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: SolveRecordEntity): Long

    @Query("UPDATE solve_records SET penalty = :penalty WHERE id = :id")
    suspend fun updatePenalty(id: Long, penalty: Int)

    @Query("DELETE FROM solve_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM solve_records")
    suspend fun deleteAll()
}

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress ORDER BY lessonId ASC")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LessonProgressEntity)
}
