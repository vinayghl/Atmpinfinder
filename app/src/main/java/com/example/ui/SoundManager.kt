package com.example.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

class SoundManager {
    private var toneGenerator: ToneGenerator? = null
    private var clickToneGenerator: ToneGenerator? = null
    private var submitToneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            clickToneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 40)
            submitToneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 20)
        } catch (e: Exception) {
            // Handle exception if any
        }
    }

    fun playClick(enabled: Boolean) {
        if (!enabled) return
        clickToneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }

    fun playSubmit(enabled: Boolean) {
        if (!enabled) return
        submitToneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 100)
    }

    fun playTick(enabled: Boolean) {
        if (!enabled) return
        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 80) // Higher volume for tick
        tg.startTone(ToneGenerator.TONE_PROP_BEEP, 20)
        tg.release()
    }

    fun playWarning(enabled: Boolean) {
        if (!enabled) return
        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tg.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 100)
        tg.release()
    }

    fun playWin(enabled: Boolean) {
        if (!enabled) return
        toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
    }

    fun playLose(enabled: Boolean) {
        if (!enabled) return
        toneGenerator?.startTone(ToneGenerator.TONE_CDMA_NETWORK_BUSY, 1000)
    }
    
    fun release() {
        toneGenerator?.release()
        toneGenerator = null
        clickToneGenerator?.release()
        clickToneGenerator = null
        submitToneGenerator?.release()
        submitToneGenerator = null
    }
}

@Composable
fun rememberSoundManager(): SoundManager {
    val soundManager = remember { SoundManager() }
    DisposableEffect(Unit) {
        onDispose {
            soundManager.release()
        }
    }
    return soundManager
}
