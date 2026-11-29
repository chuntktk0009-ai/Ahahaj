package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.LessonProgressEntity
import com.example.data.local.RubikDatabase
import com.example.data.local.RubikRepository
import com.example.data.local.SolveRecordEntity
import com.example.data.local.ThemeMode
import com.example.data.local.TimerStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = RubikDatabase.getInstance(application)
    private val prefs = AppPreferences(application)
    val repository = RubikRepository(db.solveRecordDao(), db.lessonProgressDao(), prefs)

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val easyModeDefault: StateFlow<Boolean> = prefs.easyModeDefault
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val playbackSpeed: StateFlow<Float> = prefs.playbackSpeed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)

    val solveHistory: StateFlow<List<SolveRecordEntity>> = repository.solveHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timerStats: StateFlow<TimerStats> = repository.solveHistory
        .map { RubikRepository.computeStats(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TimerStats())

    val lessonProgressMap: StateFlow<Map<Int, LessonProgressEntity>> = repository.lessonProgress
        .map { list -> list.associateBy { it.lessonId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = when (themeMode.value) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            prefs.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setEasyModeDefault(enabled: Boolean) {
        viewModelScope.launch { prefs.setEasyModeDefault(enabled) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun saveSolveTime(timeMs: Long, scramble: String) {
        viewModelScope.launch {
            repository.saveSolve(timeMs, scramble)
        }
    }

    fun togglePlusTwo(record: SolveRecordEntity) {
        viewModelScope.launch {
            val next = if (record.isPlusTwo) SolveRecordEntity.PENALTY_NONE else SolveRecordEntity.PENALTY_PLUS_TWO
            repository.updateSolvePenalty(record.id, next)
        }
    }

    fun toggleDnf(record: SolveRecordEntity) {
        viewModelScope.launch {
            val next = if (record.isDnf) SolveRecordEntity.PENALTY_NONE else SolveRecordEntity.PENALTY_DNF
            repository.updateSolvePenalty(record.id, next)
        }
    }

    fun deleteSolve(id: Long) {
        viewModelScope.launch { repository.deleteSolve(id) }
    }

    fun clearAllSolves() {
        viewModelScope.launch { repository.clearAllSolves() }
    }

    fun markLessonCompleted(lessonId: Int, quizPassed: Boolean, practicePassed: Boolean) {
        viewModelScope.launch {
            val existing = lessonProgressMap.value[lessonId]
            val finalQuiz = (existing?.quizPassed == true) || quizPassed
            val finalPractice = (existing?.practicePassed == true) || practicePassed
            repository.saveLessonProgress(
                LessonProgressEntity(
                    lessonId = lessonId,
                    isCompleted = finalQuiz && finalPractice,
                    quizPassed = finalQuiz,
                    practicePassed = finalPractice
                )
            )
        }
    }
}
