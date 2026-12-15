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

/**
 * Interaction cues backed by creator-selected React Bits Sound Lab exports (`sound_manifest.json`).
 * Default playback gain is 20% (`DEFAULT_SFX_GAIN = 0.2f`).
 */
internal enum class IrlSoundCue {
    NAVIGATION,
    DOCK,
    TOGGLE_ON,
    TOGGLE_OFF,
    CONFIRM,
    MASCOT,
    TASK_COMPLETE,
    RANK_UP,
    ACHIEVEMENT,
    SHEET_OPEN,
    AWARENESS_NOTIFICATION,
}

internal const val DEFAULT_SFX_GAIN = 0.2f

internal class IrlSounds(context: Context, private val lifecycle: Lifecycle) : AutoCloseable {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val loaded = mutableSetOf<Int>()
    private var pending: Pair<IrlSoundCue, Long>? = null
    private var activeStreamId = 0
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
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

    private val felt = pool.load(context, R.raw.irl_felt, 1)
    private val popover = pool.load(context, R.raw.irl_popover, 1)
    private val clasp = pool.load(context, R.raw.irl_clasp, 1)
    private val unclasp = pool.load(context, R.raw.irl_unclasp, 1)
    private val breeze = pool.load(context, R.raw.irl_breeze, 1)
    private val chime = pool.load(context, R.raw.irl_chime, 1)
    private val upgrade = pool.load(context, R.raw.irl_upgrade, 1)
    private val banner = pool.load(context, R.raw.irl_banner, 1)
    private val lantern = pool.load(context, R.raw.irl_lantern, 1)

    /**
     * Plays a short local cue. Samples are load-gated so early taps are not silently lost.
     * Android's sonification usage lets system ringer and Do Not Disturb policy control output.
     */
    private fun sampleFor(cue: IrlSoundCue): Int = when (cue) {
        IrlSoundCue.NAVIGATION, IrlSoundCue.CONFIRM -> felt
        IrlSoundCue.DOCK -> popover
        IrlSoundCue.TOGGLE_ON -> clasp
        IrlSoundCue.TOGGLE_OFF -> unclasp
        IrlSoundCue.MASCOT -> breeze
        IrlSoundCue.TASK_COMPLETE, IrlSoundCue.ACHIEVEMENT -> chime
        IrlSoundCue.RANK_UP -> upgrade
        IrlSoundCue.SHEET_OPEN -> banner
        IrlSoundCue.AWARENESS_NOTIFICATION -> lantern
    }

    fun play(cue: IrlSoundCue) {
        pending = null
        if (!canPlay()) return
        val sample = sampleFor(cue)
        if (sample !in loaded) {
            pending = cue to (SystemClock.uptimeMillis() + 250L)
            return
        }
        val volume = DEFAULT_SFX_GAIN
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
