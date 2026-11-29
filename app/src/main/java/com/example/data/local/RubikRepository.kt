package com.example.data.local

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

data class ChartPoint(
    val label: String,
    val avgMs: Long,
    val count: Int
)

data class TimerStats(
    val totalCount: Int = 0,
    val bestMs: Long? = null,
    val ao5Ms: Long? = null,
    val ao12Ms: Long? = null,
    val dailyChart: List<ChartPoint> = emptyList(),
    val weeklyChart: List<ChartPoint> = emptyList()
)

class RubikRepository(
    private val solveDao: SolveRecordDao,
    private val lessonDao: LessonProgressDao,
    val preferences: AppPreferences
) {
    val solveHistory: Flow<List<SolveRecordEntity>> = solveDao.observeAll()
    val lessonProgress: Flow<List<LessonProgressEntity>> = lessonDao.observeAll()

    suspend fun saveSolve(timeMs: Long, scramble: String): Long =
        solveDao.insert(SolveRecordEntity(timeMs = timeMs, scramble = scramble))

    suspend fun updateSolvePenalty(id: Long, penalty: Int) =
        solveDao.updatePenalty(id, penalty)

    suspend fun deleteSolve(id: Long) =
        solveDao.deleteById(id)

    suspend fun clearAllSolves() =
        solveDao.deleteAll()

    suspend fun saveLessonProgress(progress: LessonProgressEntity) =
        lessonDao.upsert(progress)

    companion object {
        /**
         * Tính toán thống kê chuẩn WCA (Ao5/Ao12 loại bỏ lần nhanh nhất và chậm nhất).
         */
        fun computeStats(records: List<SolveRecordEntity>): TimerStats {
            if (records.isEmpty()) return TimerStats()

            val validTimes = records.filter { !it.isDnf }.map { it.effectiveTimeMs }
            val best = validTimes.minOrNull()

            val ao5 = computeWcaAverage(records.take(5), 5)
            val ao12 = computeWcaAverage(records.take(12), 12)

            val dayFmt = SimpleDateFormat("dd/MM", Locale("vi", "VN"))
            val daily = records
                .filter { !it.isDnf }
                .groupBy { dayKey(it.timestampMs) }
                .entries
                .sortedBy { it.key }
                .takeLast(7)
                .map { (dayStartMs, list) ->
                    ChartPoint(
                        label = dayFmt.format(Date(dayStartMs)),
                        avgMs = list.map { it.effectiveTimeMs }.average().toLong(),
                        count = list.size
                    )
                }

            val weekly = records
                .filter { !it.isDnf }
                .groupBy { weekKey(it.timestampMs) }
                .entries
                .sortedBy { it.key }
                .takeLast(6)
                .map { (weekStartMs, list) ->
                    ChartPoint(
                        label = "T " + dayFmt.format(Date(weekStartMs)),
                        avgMs = list.map { it.effectiveTimeMs }.average().toLong(),
                        count = list.size
                    )
                }

            return TimerStats(
                totalCount = records.size,
                bestMs = best,
                ao5Ms = ao5,
                ao12Ms = ao12,
                dailyChart = daily,
                weeklyChart = weekly
            )
        }

        /**
         * Chuẩn WCA: Trong N lần gần nhất, tối đa 1 DNF được phép (tính là chậm nhất).
         * Loại 1 lần nhanh nhất và 1 lần chậm nhất, tính trung bình N-2 lần còn lại.
         */
        fun computeWcaAverage(recent: List<SolveRecordEntity>, n: Int): Long? {
            if (recent.size < n) return null
            val dnfCount = recent.count { it.isDnf }
            if (dnfCount >= 2) return null
            val sorted = recent.map { it.effectiveTimeMs }.sorted()
            val trimmed = sorted.subList(1, n - 1)
            return trimmed.average().toLong()
        }

        private fun dayKey(ts: Long): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = ts
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        private fun weekKey(ts: Long): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = ts
            cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun formatTimeMs(ms: Long): String {
            if (ms == Long.MAX_VALUE) return "DNF"
            val totalSeconds = ms / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val centis = (ms % 1000) / 10
            return if (minutes > 0) {
                String.format(Locale.US, "%d:%02d.%02d", minutes, seconds, centis)
            } else {
                String.format(Locale.US, "%d.%02d", seconds, centis)
            }
        }
    }
}
