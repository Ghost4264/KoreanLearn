package com.example.koreanlearn.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.compositionLocalOf

internal interface AppUiSounds {
    fun playButtonTap()
    fun playHeartLost()
}

internal object NoOpAppUiSounds : AppUiSounds {
    override fun playButtonTap() {}
    override fun playHeartLost() {}
}

internal val LocalAppUiSounds = compositionLocalOf<AppUiSounds> { NoOpAppUiSounds }

internal class ToneAppUiSounds(context: Context) : AppUiSounds {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
    private val tapFallbackTone = ToneGenerator(AudioManager.STREAM_SYSTEM, 26)

    override fun playButtonTap() {
        val systemTouchSoundsOn = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SOUND_EFFECTS_ENABLED, 1) != 0
        }.getOrDefault(true)

        if (systemTouchSoundsOn) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.42f)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                }
            } catch (_: Throwable) {
                playSoftTapFallback()
            }
            return
        }

        playSoftTapFallback()
    }

    private fun playSoftTapFallback() {
        try {
            tapFallbackTone.startTone(ToneGenerator.TONE_PROP_ACK, 32)
        } catch (_: Throwable) {
        }
    }

    override fun playHeartLost() {
        try {
            tone.startTone(ToneGenerator.TONE_PROP_NACK, 130)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            tone.release()
        } catch (_: Throwable) {
        }
        try {
            tapFallbackTone.release()
        } catch (_: Throwable) {
        }
    }
}
