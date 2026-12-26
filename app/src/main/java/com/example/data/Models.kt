package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class FunnySound(
    val displayName: String,
    val hindiLabel: String,
    val description: String,
    val accentHex: String
) {
    GIGGLE("Giggle", "Khilkhilana", "Cheeky laughing alarm", "#00E5A3"),
    RONA("Rona", "Cry Baby", "Dramatic crying siren", "#4EA8FF"),
    SQUEAK("Squeak", "Duck Squeak", "High rubber squeaky toy", "#FFB020"),
    BOING("Boing", "Spring Jump", "Cartoon bouncing boing", "#B388FF"),
    HORN("Horn", "Desi Air Horn", "Loud wake-up honk!", "#FF5A79");

    companion object {
        fun fromRaw(raw: String?): FunnySound =
            entries.firstOrNull { it.name == raw } ?: BOING
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alarmHour: Long = 22L,
    val alarmMinute: Long = 0L,
    val alarmEnabled: Boolean = true,
    val selectedSound: String = FunnySound.BOING.name,
    val penaltyTestOverride: Boolean = false,
    val journeyStartDate: String = "",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val minutesStudied: Long = 0L,
    val targetMinutes: Long = 120L,
    val penaltyActive: Boolean = false,
    val sessionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#00E5A3",
    val customCategory: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTopic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val dayNumber: Long = 0L,
    val notes: String = "",
    val codeSnippet: String = "",
    val resourceLink: String = "",
    val completed: Boolean = false,
    val quizPassed: Boolean = false,
    @ServerTimestamp val completedAt: Timestamp? = null,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HackathonEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val eventDate: String = "",
    val eventLink: String = "",
    val imageRef: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val topicHint: String = "",
    val question: String = "",
    val codeSnippet: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val selectedIndex: Long = 0L,
    val answeredCorrectly: Boolean = false,
    val source: String = "TOPIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toQuizQuestion(): QuizQuestion = QuizQuestion(
        id = questionId.ifBlank { id },
        topicHint = topicHint,
        question = question,
        codeSnippet = codeSnippet,
        options = options,
        correctIndex = correctIndex.toInt().coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        explanation = explanation
    )
}

@Keep
@IgnoreExtraProperties
data class StudyRoomMemberEntry(
    val displayName: String = "Coder",
    val todayMinutes: Long = 0L,
    val streakDays: Long = 0L,
    val pythonDone: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class StudyRoom(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val creatorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val entries: Map<String, Map<String, Any?>> = emptyMap(),
    val nudgeTargetUid: String = "",
    val nudgeSenderName: String = "",
    val nudgeSound: String = FunnySound.HORN.name,
    val nudgeToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedEntries(): List<Pair<String, StudyRoomMemberEntry>> =
        entries.map { (uid, raw) ->
            val name = (raw["displayName"] as? String).orEmpty().ifBlank { "Coder" }
            val todayMin = (raw["todayMinutes"] as? Number)?.toLong() ?: 0L
            val streak = (raw["streakDays"] as? Number)?.toLong() ?: 0L
            val pyDone = (raw["pythonDone"] as? Number)?.toLong() ?: 0L
            val updMs = (raw["updatedAtMs"] as? Number)?.toLong() ?: 0L
            uid to StudyRoomMemberEntry(name, todayMin, streak, pyDone, updMs)
        }.sortedWith(
            compareByDescending<Pair<String, StudyRoomMemberEntry>> { it.second.todayMinutes }
                .thenByDescending { it.second.streakDays }
                .thenByDescending { it.second.pythonDone }
        )
}

enum class FocusMode(
    val label: String,
    val focusSeconds: Long,
    val breakSeconds: Long
) {
    NIGHT_2H("Night 2h", 120L * 60L, 0L),
    POMO_25_5("25 / 5", 25L * 60L, 5L * 60L),
    POMO_50_10("50 / 10", 50L * 60L, 10L * 60L)
}

sealed interface AiTutorUiState {
    data object Idle : AiTutorUiState
    data object Loading : AiTutorUiState
    data class Streaming(val topicTitle: String, val text: String) : AiTutorUiState
    data class Success(val topicTitle: String, val text: String) : AiTutorUiState
    data class Error(val message: String) : AiTutorUiState
}

data class QuizQuestion(
    val id: String,
    val topicHint: String,
    val question: String,
    val codeSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val dayMin: Int = 1,
    val dayMax: Int = 60
)

data class WeeklyBarPoint(
    val dateKey: String,
    val dayLabel: String,
    val minutesStudied: Int,
    val targetMinutes: Int,
    val penaltyActive: Boolean,
    val isToday: Boolean
)

data class BadgeMilestone(
    val days: Int,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progress: Float
)

data class StreakStats(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalMinutes: Int = 0,
    val totalSessions: Int = 0,
    val daysCompletedCount: Int = 0,
    val missedYesterday: Boolean = false,
    val todayTargetMinutes: Int = 120,
    val todayStudiedMinutes: Int = 0,
    val weeklyPoints: List<WeeklyBarPoint> = emptyList(),
    val badges: List<BadgeMilestone> = emptyList()
)
