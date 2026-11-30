package com.example.gameformywords.ui.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import com.example.gameformywords.R
import java.util.Locale

class SoundEffectsManager(context: Context) {
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    } catch (e: Throwable) {
        null
    }
    
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var soundEnabled = true
    private var volume = 0.7f

    // Use Any? to avoid ClassNotFoundException in some Preview environments
    private var soundPoolInstance: Any? = try {
        SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    } catch (e: Throwable) {
        null
    }

    private var correctSoundId: Int = -1
    private var wrongSoundId: Int = -1
    private var coinRewardId: Int = -1
    private var levelCompleteId: Int = -1
    private var threeStarsId: Int = -1

    init {
        try {
            (soundPoolInstance as? SoundPool)?.let { sp ->
                // Loading new professional sounds
                correctSoundId = sp.load(context, R.raw.correct_answer, 1)
                wrongSoundId = sp.load(context, R.raw.wrong_answer, 1)
                coinRewardId = sp.load(context, R.raw.coin_reward, 1)
                levelCompleteId = sp.load(context, R.raw.level_complete, 1)
                threeStarsId = sp.load(context, R.raw.three_stars, 1)
            }
            
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    isTtsReady = true
                }
            }
        } catch (e: Throwable) {
            // Silently fail if resources or classes are unavailable (e.g. in Preview)
        }
    }

    fun speak(text: String) {
        if (isTtsReady) {
            try {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
            } catch (e: Exception) {}
        }
    }

    fun playCorrect() {
        if (correctSoundId != -1) {
            playSound(correctSoundId)
        } else {
            // Alternative programmatic sound
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 200)
        }
    }

    fun playWrong() {
        if (wrongSoundId != -1) {
            playSound(wrongSoundId)
        } else {
            // Alternative programmatic sound (less annoying)
            toneGenerator?.startTone(ToneGenerator.TONE_SUP_ERROR, 300)
        }
    }

    fun playHint() {
        // New programmatic hint sound
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 150)
    }

    fun playCoinReward() {
        playSound(coinRewardId)
    }

    fun playLevelComplete() {
        playSound(levelCompleteId)
    }

    fun playThreeStars() {
        playSound(threeStarsId)
    }

    fun playSound(soundId: Int) {
        if (!soundEnabled) return
        try {
            if (soundId != -1) {
                (soundPoolInstance as? SoundPool)?.play(soundId, volume, volume, 1, 0, 1f)
            }
        } catch (e: Exception) {}
    }

    fun setSettings(enabled: Boolean, vol: Float) {
        this.soundEnabled = enabled
        this.volume = vol
    }

    fun release() {
        try {
            toneGenerator?.release()
            (soundPoolInstance as? SoundPool)?.release()
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {}
    }
}
