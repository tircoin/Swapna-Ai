package com.example.data.local

import com.example.data.DreamAnalysisResult
import com.example.data.DreamEntity
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DreamRepository(private val dreamDao: DreamDao) {

    val allDreams: Flow<List<DreamEntity>> = dreamDao.getAllDreams()

    suspend fun saveAnalysis(result: DreamAnalysisResult): Long {
        val entity = DreamEntity(
            dreamText = result.dreamText,
            moodId = result.mood.id,
            matchedSymbolsJson = result.matchedSymbols.joinToString(",") { it.id },
            traditionalHi = result.traditionalHi,
            traditionalEn = result.traditionalEn,
            psychologicalHi = result.psychologicalHi,
            psychologicalEn = result.psychologicalEn,
            guidanceHi = result.guidanceHi,
            guidanceEn = result.guidanceEn,
            bonusReflectionHi = result.bonusReflectionHi,
            bonusReflectionEn = result.bonusReflectionEn,
            sentimentLabelEn = result.sentimentLabelEn,
            sentimentLabelHi = result.sentimentLabelHi,
            sentimentScore = result.sentimentScore,
            createdAt = result.createdAt,
            isAiGenerated = result.isAiGenerated
        )
        return dreamDao.insertDream(entity)
    }

    suspend fun restoreDream(entity: DreamEntity): Long = dreamDao.insertDream(entity)

    suspend fun deleteById(id: Long) = dreamDao.deleteDreamById(id)

    /**
     * Computes consecutive days dream logging streak from real saved dream timestamps.
     * Returns 0 if no dreams have been logged yet or if the last entry is older than yesterday.
     */
    fun calculateStreakDays(dreams: List<DreamEntity>): Int {
        if (dreams.isEmpty()) return 0

        val uniqueDays = dreams
            .map { startOfLocalDayMillis(it.createdAt) }
            .distinct()
            .sortedDescending()

        val today = startOfLocalDayMillis(System.currentTimeMillis())
        val oneDayMs = TimeUnit.DAYS.toMillis(1)

        // Streak stays active if latest entry is today or yesterday
        val first = uniqueDays.first()
        if (today - first > oneDayMs) return 0

        var streak = 1
        var expected = first - oneDayMs
        for (i in 1 until uniqueDays.size) {
            val day = uniqueDays[i]
            if (day == expected) {
                streak++
                expected -= oneDayMs
            } else if (day < expected) {
                break
            }
        }
        return streak
    }

    private fun startOfLocalDayMillis(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
