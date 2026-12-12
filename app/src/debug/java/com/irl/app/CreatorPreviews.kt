package com.irl.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.ChaoticIntensity
import com.irl.app.platform.AndroidAccess
import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationArt
import com.irl.app.platform.NotificationCopy
import com.irl.app.platform.NotificationPicture
import com.irl.app.platform.NotificationValues
import com.irl.app.platform.shouldPublishOverall

internal object CreatorPreviews {
    private const val CHANNEL = "irl_creator_tests"
    private const val TAG = "creator_sample"
    private const val MILESTONE_TAG = "creator_awareness_milestone"

    fun show(
        context: Context,
        event: MessageEvent,
        tone: NotificationPersonality,
        images: Boolean,
        sampleXp: Int,
        imported: NotificationPicture? = null,
        intensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
        recentOpenings: Int? = null,
        intention: String? = null,
    ): Boolean {
        if (!AndroidAccess(context).canNotify()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Creator preview notifications", NotificationManager.IMPORTANCE_LOW),
        )
        if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        val title = when (event) {
            MessageEvent.APP_USAGE, MessageEvent.APP_RETURN -> "Sample app · 5 min"
            MessageEvent.ELAPSED, MessageEvent.TASK_CREATED -> "Sample task · Read a chapter"
            MessageEvent.WEEKLY, MessageEvent.ACHIEVEMENT -> "Sample weekly recap · $sampleXp XP"
            else -> "Sample screen time · 50 min"
        }
        val values = NotificationValues(
                totalMinutes = 50,
                appName = "Sample app",
                appMinutes = 5,
                taskName = "Read a chapter",
                xpEarned = sampleXp,
                recentOpenings = recentOpenings,
                intention = intention,
        )
        val copy = NotificationCopy.message(event, tone, 0, values, intensity = intensity)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.irl_notification_icon)
            .setSubText("IRL Creator preview")
            .setContentTitle(title)
            .setContentText(copy)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy))
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        if (images) {
            val bitmap = imported?.bitmap ?: NotificationArt.select(event, tone, index = 0, extendedUnlocked = true,
                preferredReaction = NotificationArt.preferredReaction(event, values, intensity))
                ?.let { NotificationArt.bitmap(context, it.drawableId) }
            bitmap?.let {
                builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(bitmap).setSummaryText(copy))
            }
        }
        return try {
            manager.notify(TAG, event.ordinal, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun clear(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        MessageEvent.entries.forEach { manager.cancel(TAG, it.ordinal) }
        manager.cancel(MILESTONE_TAG, 1)
    }

    fun milestone(context: Context, bucket: Long, lastPublished: Long): Boolean {
        if (!AndroidAccess(context).canNotify()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val visible = manager.activeNotifications.any { it.tag == MILESTONE_TAG && it.id == 1 }
        val dismissed = lastPublished.takeIf { it >= 0 && !visible }
        if (!shouldPublishOverall(bucket, lastPublished, dismissed, false, visible, false)) return false
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Creator preview notifications", NotificationManager.IMPORTANCE_LOW),
        )
        if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        val sample = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.irl_notification_icon)
            .setSubText("IRL Creator simulation")
            .setContentTitle("${bucket * 5} simulated active minutes")
            .setContentText("Dismiss this sample and advance to the next milestone in Creator Tools.")
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .build()
        return try {
            manager.notify(MILESTONE_TAG, 1, sample)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
