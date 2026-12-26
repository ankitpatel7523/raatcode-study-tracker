package com.example.alarm

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

enum class MotivationContext {
    ALARM_WAKE,
    SNOOZE_DODGE,
    WRONG_ANSWER,
    QUIZ_PASS,
    GOAL_ACHIEVED,
    FOCUS_START,
    RANDOM_JOSH
}

/**
 * Offline Android TextToSpeech coach delivering funny + motivational Hinglish
 * dialogues on wake-ups, snooze dodges, quiz outcomes, and focus sessions.
 */
object MotivationVoiceManager {
    private const val TAG = "MotivationVoice"
    private const val PREFS_NAME = "raatcode_sound_prefs"
    private const val KEY_VOICE_ENABLED = "funny_motivational_voice_enabled"

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var pendingLine: String? = null

    private val alarmWakeLines = listOf(
        "Uth ja mere Python ke Sher! 10 baj gaye hain, code tere bina ro raha hai!",
        "Neend ko delete maar! Aaj ka do ghante ka target tera intezaar kar raha hai!",
        "Aaj mehnat karega to kal package bolega! Uth ja bhai, laptop khol!"
    )

    private val snoozeDodgeLines = listOf(
        "Haha! Snooze bhaag gaya! Itni aasani se aalas nahi jeetega!",
        "Pakad ke dikhao champion! Isse accha quiz solve kar le!",
        "Bade log snooze nahi karte, seedha coding shuru karte hain!"
    )

    private val wrongAnswerLines = listOf(
        "Oye! Ye kya likh diya? Dimaag ka turbo mode on karke dobara soch!",
        "Galat jawab! Koi nahi, bug fix karna hi asli coder ki pehchaan hai!",
        "Haha, compiler bhi has raha hai! Ek baar aur try kar champion!"
    )

    private val quizPassLines = listOf(
        "Waah mere Rockstar! Ek aur topic khatam, tu to machine nikla!",
        "Boom! Sahi jawab! Aaj ki trophy tere naam!",
        "Shabash! Aise hi roz ek step aage, placement pakka!"
    )

    private val goalAchievedLines = listOf(
        "Jai ho! Aaj ka goal poora! Ab tu official Night Coding Legend hai!",
        "Streak safe hai boss! Aaj tune khud ke aalas ko hara diya!",
        "Dhamaka! Target complete! Kal phir raat das baje milte hain!"
    )

    private val focusStartLines = listOf(
        "Focus lock ON! Duniya ko mute karo, ab sirf code chalega!",
        "Chalo bhai, agle session mein apna future level-up karte hain!",
        "Sher Mode ON! Phone neeche aur dimaag code par!"
    )

    fun isVoiceEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VOICE_ENABLED, true)

    fun setVoiceEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VOICE_ENABLED, enabled)
            .apply()
        if (!enabled) {
            stop()
        }
    }

    fun pickLine(category: MotivationContext): String = when (category) {
        MotivationContext.ALARM_WAKE -> alarmWakeLines.random()
        MotivationContext.SNOOZE_DODGE -> snoozeDodgeLines.random()
        MotivationContext.WRONG_ANSWER -> wrongAnswerLines.random()
        MotivationContext.QUIZ_PASS -> quizPassLines.random()
        MotivationContext.GOAL_ACHIEVED -> goalAchievedLines.random()
        MotivationContext.FOCUS_START -> focusStartLines.random()
        MotivationContext.RANDOM_JOSH -> (
            alarmWakeLines + quizPassLines + goalAchievedLines + focusStartLines
        ).random()
    }

    fun speak(context: Context, category: MotivationContext, force: Boolean = false): String {
        val line = pickLine(category)
        if (!force && !isVoiceEnabled(context)) return line
        speakText(context, line)
        return line
    }

    fun speakText(context: Context, text: String) {
        val appContext = context.applicationContext
        val currentTts = tts
        if (currentTts != null && isReady) {
            runCatching {
                currentTts.setPitch(1.06f)
                currentTts.setSpeechRate(1.05f)
                currentTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "raatcode_${System.currentTimeMillis()}")
            }.onFailure { err ->
                Log.w(TAG, "TTS speak failed", err)
            }
            return
        }

        pendingLine = text
        if (currentTts == null) {
            runCatching {
                tts = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@TextToSpeech
                        val preferredLocales = listOf(
                            Locale("en", "IN"),
                            Locale("hi", "IN"),
                            Locale.US
                        )
                        for (loc in preferredLocales) {
                            val res = engine.isLanguageAvailable(loc)
                            if (res >= TextToSpeech.LANG_AVAILABLE) {
                                engine.language = loc
                                break
                            }
                        }
                        isReady = true
                        pendingLine?.let { queued ->
                            pendingLine = null
                            engine.setPitch(1.06f)
                            engine.setSpeechRate(1.05f)
                            engine.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "raatcode_init")
                        }
                    } else {
                        Log.w(TAG, "TTS initialization failed with status=$status")
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to create TextToSpeech engine", err)
            }
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun release() {
        pendingLine = null
        isReady = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
