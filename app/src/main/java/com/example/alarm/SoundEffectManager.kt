package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.annotation.RawRes
import com.example.R
import com.example.data.FunnySound

enum class MotivationalTone(
    val title: String,
    val badge: String,
    val subtitle: String,
    val accentHex: String
) {
    VICTORY("Victory Fanfare", "Waah Boss!", "Triumphant horn chord + celebration boost", "#00E5A3"),
    POWERUP("Level-Up Power", "Sher Mode!", "Energetic rising chime for starting focus", "#4EA8FF"),
    DRUM_PUNCH("Desi Drum Sting", "Uth Ja Coder!", "Punchy drum hit + wake-up comedy josh", "#FFB020")
}

/**
 * Lifecycle-safe sound effect manager powered by Android [MediaPlayer].
 * Plays bundled funny sound assets (giggle, rona, squeak, boing, horn),
 * energetic motivational stings (victory fanfare, powerup, drum punch),
 * and ambient rain/lo-fi loops paired with funny Hinglish TTS voice cues.
 */
object SoundEffectManager {
    private const val TAG = "SoundEffectManager"
    private val lock = Any()

    @Volatile
    private var effectPlayer: MediaPlayer? = null

    @Volatile
    private var alarmPlayer: MediaPlayer? = null

    @Volatile
    private var rainPlayer: MediaPlayer? = null

    @Volatile
    private var ambientRainPlaying: Boolean = false

    @Volatile
    private var lastBadgeCount: Int = -1

    val isAmbientRainPlaying: Boolean
        get() = ambientRainPlaying

    @RawRes
    fun rawResFor(sound: FunnySound): Int = when (sound) {
        FunnySound.GIGGLE -> R.raw.sound_giggle
        FunnySound.RONA -> R.raw.sound_rona
        FunnySound.SQUEAK -> R.raw.sound_squeak
        FunnySound.BOING -> R.raw.sound_boing
        FunnySound.HORN -> R.raw.sound_horn
    }

    @RawRes
    fun motivationalRawRes(tone: MotivationalTone): Int = when (tone) {
        MotivationalTone.VICTORY -> R.raw.sound_victory_fanfare
        MotivationalTone.POWERUP -> R.raw.sound_powerup
        MotivationalTone.DRUM_PUNCH -> R.raw.sound_drum_punch
    }

    /** Play an energetic motivational sting + optional funny Hinglish dialogue. */
    fun playMotivational(
        context: Context,
        tone: MotivationalTone,
        voiceCategory: MotivationContext? = null,
        forceVoice: Boolean = false
    ): String? {
        val appContext = context.applicationContext
        synchronized(lock) {
            releasePlayer(effectPlayer)
            effectPlayer = null
            effectPlayer = buildMediaPlayer(
                context = appContext,
                resId = motivationalRawRes(tone),
                usage = AudioAttributes.USAGE_MEDIA,
                contentType = AudioAttributes.CONTENT_TYPE_MUSIC,
                looping = false,
                onFinished = { finished ->
                    synchronized(lock) {
                        if (effectPlayer === finished) {
                            releasePlayer(finished)
                            effectPlayer = null
                        } else {
                            releasePlayer(finished)
                        }
                    }
                }
            )
        }
        return if (voiceCategory != null) {
            MotivationVoiceManager.speak(appContext, voiceCategory, force = forceVoice)
        } else null
    }

    /** Play a one-shot funny sound effect via MediaPlayer. */
    fun playEffect(context: Context, sound: FunnySound, asAlarm: Boolean = false) {
        val appContext = context.applicationContext
        val usage = if (asAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
        val contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION

        synchronized(lock) {
            releasePlayer(effectPlayer)
            effectPlayer = null

            val player = buildMediaPlayer(
                context = appContext,
                resId = rawResFor(sound),
                usage = usage,
                contentType = contentType,
                looping = false,
                onFinished = { finished ->
                    synchronized(lock) {
                        if (effectPlayer === finished) {
                            releasePlayer(finished)
                            effectPlayer = null
                        } else {
                            releasePlayer(finished)
                        }
                    }
                }
            )
            effectPlayer = player
        }
    }

    /** Play a celebratory sound for study achievements (goal met, quiz passed, badge unlocked). */
    fun playAchievement(context: Context, sound: FunnySound = FunnySound.HORN) {
        val tone = if (sound == FunnySound.HORN) MotivationalTone.VICTORY else MotivationalTone.POWERUP
        val voiceCat = if (sound == FunnySound.HORN) MotivationContext.GOAL_ACHIEVED else MotivationContext.QUIZ_PASS
        playMotivational(context, tone, voiceCategory = voiceCat)
    }

    /** Play a punchy power-up chime & focus dialogue when starting the study timer. */
    fun playFocusStart(context: Context) {
        playMotivational(context, MotivationalTone.POWERUP, voiceCategory = MotivationContext.FOCUS_START)
    }

    /** Play a random cheeky sound + motivational taunt when the runaway snooze button dodges. */
    fun playSnoozeDodge(context: Context) {
        val dodgeSound = listOf(FunnySound.GIGGLE, FunnySound.SQUEAK, FunnySound.BOING).random()
        playEffect(context, dodgeSound, asAlarm = false)
        MotivationVoiceManager.speak(context, MotivationContext.SNOOZE_DODGE)
    }

    /** Play a funny taunt sound + encouraging Hinglish roast when a quiz answer is wrong. */
    fun playWrongAnswer(context: Context, sound: FunnySound = FunnySound.RONA) {
        playEffect(context, sound, asAlarm = false)
        MotivationVoiceManager.speak(context, MotivationContext.WRONG_ANSWER)
    }

    /** Play a single alarm alert chime (used by StudyAlarmReceiver). */
    fun playAlarmOnce(context: Context, sound: FunnySound) {
        playEffect(context, sound, asAlarm = true)
    }

    /** Start looping the chosen funny sound on the alarm stream using MediaPlayer. */
    fun startAlarmLoop(context: Context, sound: FunnySound) {
        val appContext = context.applicationContext
        synchronized(lock) {
            releasePlayer(alarmPlayer)
            alarmPlayer = null

            alarmPlayer = buildMediaPlayer(
                context = appContext,
                resId = rawResFor(sound),
                usage = AudioAttributes.USAGE_ALARM,
                contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION,
                looping = true,
                onFinished = { finished ->
                    synchronized(lock) {
                        if (alarmPlayer === finished) {
                            releasePlayer(finished)
                            alarmPlayer = null
                        } else {
                            releasePlayer(finished)
                        }
                    }
                }
            )
        }
        MotivationVoiceManager.speak(appContext, MotivationContext.ALARM_WAKE)
    }

    /** Toggle seamless ambient rain/lo-fi background loop for focus sessions. */
    fun toggleAmbientRain(context: Context): Boolean {
        val appContext = context.applicationContext
        synchronized(lock) {
            return if (ambientRainPlaying) {
                releasePlayer(rainPlayer)
                rainPlayer = null
                ambientRainPlaying = false
                false
            } else {
                releasePlayer(rainPlayer)
                rainPlayer = buildMediaPlayer(
                    context = appContext,
                    resId = R.raw.sound_rain_lofi,
                    usage = AudioAttributes.USAGE_MEDIA,
                    contentType = AudioAttributes.CONTENT_TYPE_MUSIC,
                    looping = true,
                    onFinished = { finished ->
                        synchronized(lock) {
                            if (rainPlayer === finished) {
                                releasePlayer(finished)
                                rainPlayer = null
                                ambientRainPlaying = false
                            } else {
                                releasePlayer(finished)
                            }
                        }
                    }
                )
                ambientRainPlaying = rainPlayer != null
                ambientRainPlaying
            }
        }
    }

    /** Stop only the ambient rain focus loop. */
    fun stopAmbientRain() {
        synchronized(lock) {
            releasePlayer(rainPlayer)
            rainPlayer = null
            ambientRainPlaying = false
        }
    }

    /** Stop only the looping alarm MediaPlayer. */
    fun stopAlarm() {
        synchronized(lock) {
            releasePlayer(alarmPlayer)
            alarmPlayer = null
        }
    }

    /** Stop and release all active MediaPlayer & TTS instances. */
    fun releaseAll() {
        synchronized(lock) {
            releasePlayer(alarmPlayer)
            alarmPlayer = null
            releasePlayer(rainPlayer)
            rainPlayer = null
            ambientRainPlaying = false
            releasePlayer(effectPlayer)
            effectPlayer = null
        }
        MotivationVoiceManager.release()
    }

    /** Track unlocked badge count so newly earned badges play an achievement fanfare once. */
    fun checkBadgeUnlock(currentUnlockedCount: Int): Boolean {
        val previous = lastBadgeCount
        lastBadgeCount = currentUnlockedCount
        return previous >= 0 && currentUnlockedCount > previous
    }

    fun resetBadgeTracker() {
        lastBadgeCount = -1
    }

    private fun buildMediaPlayer(
        context: Context,
        @RawRes resId: Int,
        usage: Int,
        contentType: Int,
        looping: Boolean,
        onFinished: (MediaPlayer) -> Unit
    ): MediaPlayer? {
        val player = MediaPlayer()
        return try {
            val afd = context.resources.openRawResourceFd(resId)
                ?: run {
                    player.release()
                    return null
                }
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
            )
            afd.use { descriptor ->
                player.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
            }
            player.isLooping = looping
            player.setOnPreparedListener { mp ->
                runCatching { mp.start() }
                    .onFailure { err ->
                        Log.w(TAG, "MediaPlayer start failed", err)
                        onFinished(mp)
                    }
            }
            player.setOnCompletionListener { mp ->
                if (!looping) {
                    onFinished(mp)
                }
            }
            player.setOnErrorListener { mp, what, extra ->
                Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                onFinished(mp)
                true
            }
            player.prepareAsync()
            player
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize MediaPlayer for resId=$resId", e)
            runCatching { player.release() }
            null
        }
    }

    private fun releasePlayer(player: MediaPlayer?) {
        if (player == null) return
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching {
            player.reset()
        }
        runCatching {
            player.release()
        }
    }
}
