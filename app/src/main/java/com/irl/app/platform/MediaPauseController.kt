package com.irl.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Pauses currently active media playback across system players when a focus timer or Reels cap
 * triggers, using standard AudioManager media keys and a brief audio-focus gain pulse with zero
 * extra permissions.
 */
internal object MediaPauseController {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    fun pauseActiveMedia(context: Context) {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        runCatching {
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
        }
        if (Build.VERSION.SDK_INT >= 26 && runCatching { audioManager.isMusicActive }.getOrDefault(false)) {
            runCatching {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .build()
                if (audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    mainHandler.postDelayed({ runCatching { audioManager.abandonAudioFocusRequest(focusRequest) } }, 280L)
                }
            }
        }
    }
}
