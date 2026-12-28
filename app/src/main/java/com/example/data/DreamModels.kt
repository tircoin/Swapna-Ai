package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DreamMood(
    val id: String,
    val labelHi: String,
    val labelEn: String,
    val emoji: String,
    val sentimentOffset: Double
) {
    SCARED(
        id = "scared",
        labelHi = "डर",
        labelEn = "Scared",
        emoji = "😨",
        sentimentOffset = -0.35
    ),
    HAPPY(
        id = "happy",
        labelHi = "खुश",
        labelEn = "Happy",
        emoji = "😊",
        sentimentOffset = 0.45
    ),
    CONFUSED(
        id = "confused",
        labelHi = "उलझन",
        labelEn = "Confused",
        emoji = "🌀",
        sentimentOffset = -0.1
    ),
    CALM(
        id = "calm",
        labelHi = "शांत",
        labelEn = "Calm",
        emoji = "🧘",
        sentimentOffset = 0.3
    );

    companion object {
        fun fromId(id: String): DreamMood =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CALM
    }
}

enum class SpeechLanguage(
    val localeTag: String,
    val shortLabel: String,
    val displayLabel: String
) {
    HINDI(localeTag = "hi-IN", shortLabel = "हिंदी", displayLabel = "हिंदी (hi-IN)"),
    ENGLISH(localeTag = "en-IN", shortLabel = "EN", displayLabel = "English (en-IN)")
}

data class DreamSymbol(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val category: String,
    val emoji: String,
    val sentiment: String,
    val keywords: List<String>,
    val traditionalEn: String,
    val traditionalHi: String,
    val psychologicalEn: String,
    val psychologicalHi: String,
    val guidanceEn: String,
    val guidanceHi: String
)

data class DreamAnalysisResult(
    val dreamText: String,
    val mood: DreamMood,
    val matchedSymbols: List<DreamSymbol>,
    val traditionalHi: String,
    val traditionalEn: String,
    val psychologicalHi: String,
    val psychologicalEn: String,
    val guidanceHi: String,
    val guidanceEn: String,
    val bonusReflectionHi: String,
    val bonusReflectionEn: String,
    val sentimentLabelEn: String,
    val sentimentLabelHi: String,
    val sentimentScore: Int, // 0..100
    val createdAt: Long = System.currentTimeMillis(),
    val isAiGenerated: Boolean = false
)

@Entity(tableName = "dream_entries")
data class DreamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dreamText: String,
    val moodId: String,
    val matchedSymbolsJson: String, // comma-separated symbol IDs for fast offline lookup
    val traditionalHi: String,
    val traditionalEn: String,
    val psychologicalHi: String,
    val psychologicalEn: String,
    val guidanceHi: String,
    val guidanceEn: String,
    val bonusReflectionHi: String,
    val bonusReflectionEn: String,
    val sentimentLabelEn: String,
    val sentimentLabelHi: String,
    val sentimentScore: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val isAiGenerated: Boolean = false
) {
    val mood: DreamMood get() = DreamMood.fromId(moodId)
    val symbolIds: List<String>
        get() = matchedSymbolsJson.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
