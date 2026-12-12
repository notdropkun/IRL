package com.irl.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.irl.app.R

/** Interaction cues backed by locally synthesized IRL sound assets. */
internal enum class IrlSoundCue {
    NAVIGATION,
    TOGGLE,
    CONFIRM,
    MASCOT,
    TASK_COMPLETE,
    RANK_UP,
    ACHIEVEMENT,
}

internal class IrlSounds(context: Context, private val lifecycle: Lifecycle) : AutoCloseable {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val loaded = mutableSetOf<Int>()
    private var pending: Pair<IrlSoundCue, Long>? = null
    private var activeStreamId = 0
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status != 0) return@setOnLoadCompleteListener
            loaded += sampleId
            val queued = pending ?: return@setOnLoadCompleteListener
            if (SystemClock.uptimeMillis() > queued.second) pending = null
            else if (sampleFor(queued.first) == sampleId) play(queued.first)
        }
    }
    private val click = pool.load(context, R.raw.irl_type_click, 1)
    private val toggle = pool.load(context, R.raw.irl_toggle, 1)
    private val confirm = pool.load(context, R.raw.irl_confirm, 1)
    private val mascot = pool.load(context, R.raw.irl_mascot, 1)
    private val completion = pool.load(context, R.raw.irl_completion_chime, 1)
    private val rankUp = pool.load(context, R.raw.irl_rank_up, 1)
    private val achievement = pool.load(context, R.raw.irl_achievement, 1)

    /**
     * Plays a short local cue. Samples are load-gated so early taps are not silently lost.
     * Android's sonification usage lets system ringer and Do Not Disturb policy control output.
     */
    private fun sampleFor(cue: IrlSoundCue): Int = when (cue) {
            IrlSoundCue.NAVIGATION -> click
            IrlSoundCue.TOGGLE -> toggle
            IrlSoundCue.CONFIRM -> confirm
            IrlSoundCue.MASCOT -> mascot
            IrlSoundCue.TASK_COMPLETE -> completion
            IrlSoundCue.RANK_UP -> rankUp
            IrlSoundCue.ACHIEVEMENT -> achievement
    }

    fun play(cue: IrlSoundCue) {
        pending = null
        if (!canPlay()) return
        val sample = sampleFor(cue)
        if (sample !in loaded) {
            pending = cue to (SystemClock.uptimeMillis() + 250L)
            return
        }
        val volume = when (cue) {
            IrlSoundCue.NAVIGATION, IrlSoundCue.TOGGLE -> .34f
            IrlSoundCue.CONFIRM, IrlSoundCue.MASCOT -> .42f
            IrlSoundCue.TASK_COMPLETE -> .55f
            IrlSoundCue.RANK_UP, IrlSoundCue.ACHIEVEMENT -> .62f
        }
        if (activeStreamId != 0) pool.stop(activeStreamId)
        activeStreamId = pool.play(sample, volume, volume, 1, 0, 1f)
    }

    fun click() = play(IrlSoundCue.NAVIGATION)
    fun completion() = play(IrlSoundCue.TASK_COMPLETE)

    private fun canPlay(): Boolean = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
        !MascotAudioOwner.isPlaying &&
        audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL &&
        audioManager.getStreamVolume(AudioManager.STREAM_SYSTEM) > 0

    fun stop() {
        pending = null
        if (activeStreamId != 0) pool.stop(activeStreamId)
        activeStreamId = 0
    }

    override fun close() {
        stop()
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}

@Composable
internal fun rememberIrlSounds(enabled: Boolean): IrlSounds? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sounds = remember(context, lifecycle, enabled) {
        if (enabled) IrlSounds(context.applicationContext, lifecycle) else null
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { sounds?.stop() }
    DisposableEffect(sounds) { onDispose { sounds?.close() } }
    return sounds
}
