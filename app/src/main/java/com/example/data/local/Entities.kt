package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "solve_records")
data class SolveRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timeMs: Long,
    val penalty: Int = PENALTY_NONE, // 0 = Bình thường, 1 = +2 giây, 2 = DNF
    val scramble: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val isDnf: Boolean get() = penalty == PENALTY_DNF
    val isPlusTwo: Boolean get() = penalty == PENALTY_PLUS_TWO

    val effectiveTimeMs: Long
        get() = when (penalty) {
            PENALTY_DNF -> Long.MAX_VALUE
            PENALTY_PLUS_TWO -> timeMs + 2000L
            else -> timeMs
        }

    companion object {
        const val PENALTY_NONE = 0
        const val PENALTY_PLUS_TWO = 1
        const val PENALTY_DNF = 2
    }
}

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: Int,
    val isCompleted: Boolean = false,
    val quizPassed: Boolean = false,
    val practicePassed: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)
