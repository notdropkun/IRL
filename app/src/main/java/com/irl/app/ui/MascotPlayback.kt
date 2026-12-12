package com.irl.app.ui

import android.content.res.AssetManager
import android.media.MediaPlayer
import java.io.FileNotFoundException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume

internal data class MascotPose(
    val mouth: String = "closed",
    val eyes: String = "neutral",
    val gesture: String = "none",
)

internal data class MascotPlayback(
    val caption: String,
    val pose: MascotPose = MascotPose(),
    val isSpeaking: Boolean = false,
    val audioPositionMs: Int = 0,
    /** Playback-relative end of this cue; gestures should reset at this position. */
    val gestureUntilMs: Int = 0,
)

@Composable
internal fun mascotCaption(id: String, fallback: String): String {
    val assets = LocalContext.current.assets
    return remember(assets, id, fallback) { MascotDialogueCatalog.caption(assets, id) ?: fallback }
}

private data class MascotLine(val subtitle: String, val expression: String, val gesture: String)

/** Caption catalogue and small interaction selectors used by Compose callers. */
internal object MascotDialogueCatalog {
    @Volatile private var cached: Map<String, MascotLine>? = null

    fun caption(assets: AssetManager, id: String): String? = line(assets, id)?.subtitle

    fun fallback(assets: AssetManager, id: String?, suppliedCaption: String): MascotPlayback {
        val entry = id?.let { line(assets, it) }
        val pose = entry?.let { MascotPose(eyes = it.expression, gesture = it.gesture) } ?: MascotPose()
        return MascotPlayback(entry?.subtitle?.takeIf(String::isNotBlank) ?: suppliedCaption, pose,
            gestureUntilMs = if (pose.gesture == "none") 0 else 900)
    }

    /** Choose a local-time greeting not present in [recentIds]; night stays silent. */
    fun greetingId(localHour: Int, recentIds: Set<String>, muted: Boolean = false): String? {
        if (muted || localHour !in 0..23) return null
        val candidates = when (localHour) {
            in 5..11 -> listOf("return_morning_a", "return_morning_b")
            in 12..16 -> listOf("return_afternoon_a", "return_afternoon_b")
            in 17..21 -> listOf("return_evening_a", "return_evening_b")
            else -> return null
        }
        return candidates.firstOrNull { it !in recentIds }
    }

    /** A mascot tap offers a greeting only during daytime and never overrides mute. */
    fun tapLineId(localHour: Int, recentIds: Set<String>, muted: Boolean = false): String? =
        greetingId(localHour, recentIds, muted)

    private fun line(assets: AssetManager, id: String): MascotLine? {
        if (!id.matches(Regex("[a-z0-9_]+"))) return null
        val snapshot = cached ?: synchronized(this) {
            cached ?: runCatching {
                val root = assets.open("mascot/dialogue.json").bufferedReader().use { JSONObject(it.readText()) }
                val entries = root.getJSONArray("dialogue")
                buildMap {
                    for (index in 0 until entries.length()) {
                        val item = entries.getJSONObject(index)
                        val key = item.getString("id")
                        val expression = item.getString("expression")
                        val gesture = item.getString("gesture")
                        if (key.matches(Regex("[a-z0-9_]+")) && expression in EYES && gesture in GESTURES)
                            put(key, MascotLine(item.getString("subtitle"), expression, gesture))
                    }
                }
            }.getOrDefault(emptyMap()).also { cached = it }
        }
        return snapshot[id]
    }

    private val EYES = setOf("neutral", "smile", "squint", "blink", "wide")
    private val GESTURES = setOf("none", "nod", "point", "tilt", "shrug")
}

internal object MascotAudioOwner {
    @Volatile private var active: MediaPlayer? = null
    val isPlaying: Boolean get() = active != null
    fun owns(player: MediaPlayer): Boolean = active === player
    @Synchronized fun claim(player: MediaPlayer) {
        active?.takeIf { it !== player }?.runCatching { stop() }
        active = player
    }
    @Synchronized fun release(player: MediaPlayer) { if (active === player) active = null }
}

private data class MascotCue(val ms: Int, val pose: MascotPose)
private data class MascotClip(val caption: String, val cues: List<MascotCue>)

private fun AssetManager.mascotClip(id: String): MascotClip {
    val root = open("mascot/$id.json").bufferedReader().use { JSONObject(it.readText()) }
    val entries = root.getJSONArray("cues")
    var previous = -1
    val cues = List(entries.length()) { index ->
        val entry = entries.getJSONObject(index)
        val time = entry.getInt("ms")
        require(time > previous)
        previous = time
        val mouth = entry.getString("mouth")
        val eyes = entry.getString("eyes")
        val gesture = entry.getString("gesture")
        require(mouth in setOf("closed", "open", "wide", "round", "teeth"))
        require(eyes in setOf("neutral", "smile", "squint", "blink", "wide"))
        require(gesture in setOf("none", "nod", "point", "tilt", "shrug"))
        MascotCue(time, MascotPose(mouth, eyes, gesture))
    }
    require(cues.firstOrNull()?.ms == 0)
    require(cues.first().pose.mouth == "closed" && cues.last().pose.mouth == "closed")
    return MascotClip(root.getString("caption").also { require(it.isNotBlank()) }, cues)
}

/** Pass null when skipped or hidden. Change [request] to replay the same line. */
@Composable
internal fun rememberMascotPlayback(
    id: String?,
    request: Int,
    fallbackCaption: String = "",
    muted: Boolean,
    reducedMotion: Boolean,
): MascotPlayback {
    val assets = LocalContext.current.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val fallback = remember(assets, id, fallbackCaption) { MascotDialogueCatalog.fallback(assets, id, fallbackCaption) }
    var consumed by remember(id, request) { mutableStateOf(false) }
    var state by remember(id, request, fallbackCaption, muted, reducedMotion) {
        mutableStateOf(fallback)
    }
    LaunchedEffect(id, request, muted, reducedMotion, lifecycle, fallback) {
        val clipId = id?.takeIf { it.matches(Regex("[a-z0-9_]+")) }
        state = fallback
        if (clipId == null || consumed) return@LaunchedEffect
        consumed = true
        if (muted || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@LaunchedEffect
        val clip = runCatching { assets.mascotClip(clipId) }.getOrNull() ?: return@LaunchedEffect
        state = fallback.copy(caption = clip.caption)
        val player = MediaPlayer()
        var ended = false
        var started = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                ended = true
                if (started) player.pause()
                state = fallback.copy(caption = clip.caption)
            }
        }
        lifecycle.addObserver(observer)
        try {
            val recording = try {
                assets.openFd("mascot/$clipId.flac")
            } catch (_: FileNotFoundException) {
                assets.openFd("mascot/$clipId.wav")
            }
            recording.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            val prepared = suspendCancellableCoroutine { continuation ->
                player.setOnPreparedListener { if (continuation.isActive) continuation.resume(true) }
                player.setOnErrorListener { _, _, _ ->
                    if (continuation.isActive) continuation.resume(false)
                    true
                }
                player.prepareAsync()
            }
            if (!prepared || ended || clip.cues.last().ms > player.duration) return@LaunchedEffect
            player.setOnCompletionListener { ended = true }
            player.setOnErrorListener { _, _, _ -> ended = true; true }
            MascotAudioOwner.claim(player)
            player.start()
            started = true
            while (!ended) {
                withFrameNanos {
                    if (!MascotAudioOwner.owns(player)) ended = true
                    if (!ended) {
                        val position = player.currentPosition
                        val cueIndex = clip.cues.indexOfLast { it.ms <= position }.coerceAtLeast(0)
                        val pose = if (reducedMotion) MascotPose() else clip.cues[cueIndex].pose
                        val nextCueMs = clip.cues.getOrNull(cueIndex + 1)?.ms ?: player.duration
                        state = MascotPlayback(clip.caption, pose, true, position,
                            if (pose.gesture == "none") 0 else nextCueMs)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A missing recording leaves the caption available.
        } finally {
            lifecycle.removeObserver(observer)
            MascotAudioOwner.release(player)
            player.release()
            state = fallback.copy(caption = clip.caption)
        }
    }
    return state
}
