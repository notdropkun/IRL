package com.irl.app.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import com.irl.app.R
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.ChaoticIntensity

internal enum class NotificationImageCategory { PROFESSIONAL, REACTION }

internal data class NotificationPicture(val id: String, val bitmap: Bitmap)

internal data class NotificationImage(
    val id: String,
    val title: String,
    @get:DrawableRes val drawableId: Int,
    val localPath: String,
    val packId: String,
    val category: NotificationImageCategory,
    val events: Set<MessageEvent>,
    val tones: Set<NotificationPersonality>,
    val moodTags: Set<String>,
    val reactionTags: Set<String>,
    val source: String = "Original artwork generated for IRL with OpenAI ImageGen",
    val author: String = "IRL art direction / OpenAI ImageGen",
    val license: String = "Original generated artwork supplied for IRL distribution",
    val licenseUrl: String? = null,
)

internal data class NotificationImagePack(
    val id: String,
    val title: String,
    val images: List<NotificationImage>,
    val requiresReward: Boolean = false,
)

internal object NotificationArt {
    val packs: List<NotificationImagePack> by lazy {
        listOf(
            NotificationImagePack("professional", "Professional Image Pack", professional),
            NotificationImagePack("starter", "Starter Meme Pack", starterReactionImages),
            NotificationImagePack("extended", "Extended Meme Pack", extendedReactionImages, requiresReward = true),
        )
    }

    private val bitmaps by lazy { LruCache<Int, Bitmap>(6) }

    fun select(
        event: MessageEvent,
        personality: NotificationPersonality,
        index: Int,
        extendedUnlocked: Boolean,
        recentIds: Set<String> = emptySet(),
        preferredReaction: String? = null,
    ): NotificationImage? {
        val eligible = packs.asSequence()
            .filter { !it.requiresReward || extendedUnlocked }
            .flatMap { it.images.asSequence() }
            .filter { personality in it.tones && event in it.events }
            .toList()
        if (eligible.isEmpty()) return null
        val start = Math.floorMod(index, eligible.size)
        val candidates = (eligible.drop(start) + eligible.take(start)).filter { it.id !in recentIds }
        return candidates.firstOrNull { preferredReaction != null && preferredReaction in it.reactionTags }
            ?: candidates.firstOrNull()
    }

    fun preferredReaction(event: MessageEvent, values: NotificationValues, intensity: ChaoticIntensity): String? = when {
        values.intention != null -> "disbelief"
        values.recentOpenings != null -> if (intensity == ChaoticIntensity.MILD) "deadpan" else "side-eye"
        event == MessageEvent.TASK_COMPLETED -> if (intensity == ChaoticIntensity.MENACE) "mic drop" else "small win"
        event == MessageEvent.EXTENDED && intensity == ChaoticIntensity.MENACE -> "side-eye"
        else -> null
    }

    fun bitmap(context: Context, @DrawableRes drawableId: Int): Bitmap? {
        return bitmaps.get(drawableId) ?: BitmapFactory.decodeResource(context.resources, drawableId)?.also {
            bitmaps.put(drawableId, it)
        }
    }

    private val awareness = setOf(MessageEvent.SCREEN, MessageEvent.APP_USAGE)
    private val task = setOf(MessageEvent.TASK_CREATED, MessageEvent.ELAPSED, MessageEvent.FOLLOW_UP)
    private val celebrate = setOf(MessageEvent.TASK_COMPLETED, MessageEvent.ACHIEVEMENT, MessageEvent.WEEKLY)

    private val professional = listOf(
        professional("time_awareness", "Time Awareness", R.drawable.irl_prof_time_awareness,
            awareness + MessageEvent.EXTENDED, "calm", "clock"),
        professional("take_a_break", "Take a Break", R.drawable.irl_prof_take_a_break,
            setOf(MessageEvent.EXTENDED, MessageEvent.APP_RETURN, MessageEvent.FOLLOW_UP), "spacious", "pause"),
        professional("intentional_focus", "Intentional Focus", R.drawable.irl_prof_intentional_focus,
            awareness + setOf(MessageEvent.APP_RETURN, MessageEvent.TASK_CREATED), "attentive", "focus"),
        professional("task_progress", "Task Progress", R.drawable.irl_prof_task_progress,
            task + MessageEvent.TASK_COMPLETED, "centered", "checkmark"),
        professional("weekly_achievement", "Weekly Achievement", R.drawable.irl_prof_weekly_achievement,
            celebrate, "positive", "achievement"),
    )

    private fun professional(
        id: String, title: String, @DrawableRes drawableId: Int, events: Set<MessageEvent>, mood: String, reaction: String,
    ) = NotificationImage(
        id, title, drawableId, "drawable-nodpi/irl_prof_${id}.jpg", "professional",
        NotificationImageCategory.PROFESSIONAL, events,
        setOf(NotificationPersonality.CASUAL, NotificationPersonality.MINIMAL, NotificationPersonality.COZY),
        setOf(mood), setOf(reaction),
    )

}
