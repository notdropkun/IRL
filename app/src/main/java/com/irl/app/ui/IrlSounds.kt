package com.irl.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.irl.app.R

internal class IrlSounds(context: Context, private val lifecycle: Lifecycle) : AutoCloseable {
    private val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val click = pool.load(context, R.raw.irl_type_click, 1)
    private val completion = pool.load(context, R.raw.irl_completion_chime, 1)

    fun click() = play(click)
    fun completion() = play(completion)

    private fun play(sample: Int) {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !MascotAudioOwner.isPlaying) {
            pool.play(sample, .58f, .58f, 1, 0, 1f)
        }
    }

    override fun close() { pool.release() }
}

@Composable
internal fun rememberIrlSounds(enabled: Boolean): IrlSounds? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sounds = remember(context, lifecycle, enabled) {
        if (enabled) IrlSounds(context.applicationContext, lifecycle) else null
    }
    DisposableEffect(sounds) { onDispose { sounds?.close() } }
    return sounds
}
