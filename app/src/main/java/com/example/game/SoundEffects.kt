package com.example.game

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight, crash-safe sound chimes using Android's built-in ToneGenerator.
 * Respects user mute toggle and requires zero external audio files.
 */
class SoundEffects {
    private var toneGenerator: ToneGenerator? = null
    @Volatile var enabled: Boolean = true

    private fun getTone(): ToneGenerator? {
        if (!enabled) return null
        return try {
            toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 38).also {
                toneGenerator = it
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun playMatch(combo: Int) = withContext(Dispatchers.Default) {
        if (!enabled) return@withContext
        val tone = when {
            combo >= 4 -> ToneGenerator.TONE_PROP_BEEP2
            combo >= 2 -> ToneGenerator.TONE_PROP_ACK
            else -> ToneGenerator.TONE_PROP_BEEP
        }
        runCatching { getTone()?.startTone(tone, 80) }
    }

    suspend fun playInvalidSwap() = withContext(Dispatchers.Default) {
        if (!enabled) return@withContext
        runCatching { getTone()?.startTone(ToneGenerator.TONE_PROP_NACK, 90) }
    }

    suspend fun playWin() = withContext(Dispatchers.Default) {
        if (!enabled) return@withContext
        runCatching { getTone()?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180) }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
