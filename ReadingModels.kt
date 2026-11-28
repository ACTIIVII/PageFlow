package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

data class DocumentItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val text: String,
    val sentences: List<String>,
)

enum class TimerMode {
    READ,
    REST,
}

enum class SceneTheme(val index: Int, val label: String) {
    MOUNTAINS(0, "Tog’lar"),
    FOREST(1, "O’rmon"),
    LAKE(2, "Ko’l");

    companion object {
        fun fromIndex(index: Int): SceneTheme = entries.find { it.index == index } ?: MOUNTAINS
    }
}

enum class SpeechLanguage(val code: String, val label: String, val locale: Locale) {
    UZ("uz", "O’zbekcha", Locale("uz", "UZ")),
    RU("ru", "Русский", Locale("ru", "RU")),
    EN("en", "English", Locale("en", "US"));

    companion object {
        fun fromCode(code: String): SpeechLanguage = entries.find { it.code == code } ?: UZ
    }
}

data class VoiceOption(
    val name: String,
    val displayName: String,
    val localeTag: String,
)

data class ReadingStats(
    val todaySeconds: Int = 0,
    val totalMinutes: Int = 0,
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val streakDays: Int = 0,
)

data class ReadingUiState(
    val userName: String = "Mehmon",
    val goalMinutes: Int = 30,
    val readMinutes: Int = 25,
    val restMinutes: Int = 5,
    val scene: SceneTheme = SceneTheme.MOUNTAINS,
    val themePreference: Int = 0, // 0: Tizim, 1: Yorug’, 2: Tungi
    val documents: List<DocumentItem> = emptyList(),
    val activeDocumentId: String? = null,
    val currentSentenceIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isExtracting: Boolean = false,
    val timerMode: TimerMode = TimerMode.READ,
    val sessionSeconds: Int = 0,
    val restSecondsLeft: Int = 0,
    val statusMessage: String = "Tayyor",
    val isRestStatus: Boolean = false,
    val language: SpeechLanguage = SpeechLanguage.UZ,
    val availableVoices: List<VoiceOption> = emptyList(),
    val selectedVoiceName: String? = null,
    val speechRate: Float = 1.0f,
    val ttsReady: Boolean = false,
    val isCameraActive: Boolean = false,
    val cameraMessage: String = "Ko’z tekshirgich: kamera ko’rinishi. Charchoqni aniqlash keyingi versiyada qo’shiladi.",
    val stats: ReadingStats = ReadingStats(),
) {
    val activeDocument: DocumentItem?
        get() = documents.find { it.id == activeDocumentId }

    val activeSentences: List<String>
        get() = activeDocument?.sentences.orEmpty()

    val clockSecondsLeft: Int
        get() = if (timerMode == TimerMode.READ) {
            max(0, readMinutes * 60 - sessionSeconds)
        } else {
            max(0, restSecondsLeft)
        }
}

object ReadingStatsCalculator {
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = synchronized(dateFormatter) {
        dateFormatter.format(Calendar.getInstance().time)
    }

    fun formatClock(seconds: Int): String {
        val safe = max(0, seconds)
        val m = safe / 60
        val s = safe % 60
        return "$m:${s.toString().padStart(2, '0')}"
    }

    fun compute(days: Map<String, Int>, goalMinutes: Int, today: String = todayKey()): ReadingStats {
        val todaySec = days[today] ?: 0
        val totalMinutesDouble = days.values.sum() / 60.0
        val level = 1 + floor(sqrt(totalMinutesDouble / 5.0)).toInt()
        val levelStart = 5.0 * (level - 1) * (level - 1)
        val levelEnd = 5.0 * level * level
        val progress = if (levelEnd > levelStart) {
            ((totalMinutesDouble - levelStart) / (levelEnd - levelStart)).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val goalSec = max(1, goalMinutes) * 60
        val cal = Calendar.getInstance()
        if (todaySec < goalSec) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (true) {
            val key = synchronized(dateFormatter) { dateFormatter.format(cal.time) }
            if ((days[key] ?: 0) >= goalSec) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        return ReadingStats(
            todaySeconds = todaySec,
            totalMinutes = totalMinutesDouble.toInt(),
            level = level,
            levelProgress = progress,
            streakDays = streak,
        )
    }
}
