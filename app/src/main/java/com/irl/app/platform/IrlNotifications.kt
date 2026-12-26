package com.irl.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.graphics.createBitmap
import com.irl.app.MainActivity
import com.irl.app.R
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import java.util.concurrent.TimeUnit

internal object Delivery {
    const val REPLY_KEY = "irl_task_reply"
    const val REPLY = "com.irl.app.action.REPLY"
    const val START = "com.irl.app.action.START"
    const val COMPLETE = "com.irl.app.action.COMPLETE"
    const val COMPLETE_AND_LOCK = "com.irl.app.action.COMPLETE_AND_LOCK"
    const val EXTEND = "com.irl.app.action.EXTEND"
    const val CANCEL = "com.irl.app.action.CANCEL"
    const val DISMISS = "com.irl.app.action.DISMISS"
    const val DISMISS_ACTIVE_TASK = "com.irl.app.action.DISMISS_ACTIVE_TASK"
    const val RESTORE_TASK = "com.irl.app.action.RESTORE_TASK"
    const val DISMISS_DRAFT = "com.irl.app.action.DISMISS_DRAFT"
    const val DISMISS_OVERALL = "com.irl.app.action.DISMISS_OVERALL"
    const val DISMISS_APP = "com.irl.app.action.DISMISS_APP"
    const val RADAR_FEEDBACK = "com.irl.app.action.RADAR_FEEDBACK"
    const val TIMER = "com.irl.app.action.TIMER"

    fun pending(
        context: Context,
        action: String,
        id: String,
        minutes: Int? = null,
        reply: Boolean = false,
    ): PendingIntent = requireNotNull(pendingIntent(context, action, id, minutes, reply, PendingIntent.FLAG_UPDATE_CURRENT))

    fun radarFeedbackPending(
        context: Context,
        feedbackId: String,
        pattern: RadarPattern,
        variantKey: String,
        helpful: Boolean,
    ): PendingIntent {
        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            action = RADAR_FEEDBACK
            data = Uri.Builder()
                .scheme("irl")
                .authority("delivery")
                .appendPath(feedbackId)
                .appendPath(pattern.name)
                .appendPath(variantKey)
                .appendPath(if (helpful) "1" else "0")
                .build()
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    fun existing(context: Context, action: String, id: String): PendingIntent? =
        pendingIntent(context, action, id, null, false, PendingIntent.FLAG_NO_CREATE)

    private fun pendingIntent(
        context: Context, action: String, id: String, minutes: Int?, reply: Boolean, flags: Int,
    ): PendingIntent? {
        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            this.action = action
            data = Uri.Builder().scheme("irl").authority("delivery").appendPath(id).apply {
                if (minutes != null) appendPath(minutes.toString())
            }.build()
        }
        val mutability = if (!reply) PendingIntent.FLAG_IMMUTABLE
            else if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE
            else 0
        return PendingIntent.getBroadcast(context, 0, intent, mutability or flags)
    }
}

internal class IrlNotifications(private val context: Context, private val access: AndroidAccess) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun channels() {
        val lanternSound = Uri.parse("android.resource://${context.packageName}/${R.raw.irl_lantern}")
        val notificationAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        manager?.createNotificationChannels(
            listOf(
                NotificationChannel(SCREEN_CHANNEL, "Overall screen-time awareness", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Ongoing measured screen time and quick task creation" },
                NotificationChannel(SCREEN_MILESTONE_CHANNEL, "Screen-time pop-ups", NotificationManager.IMPORTANCE_HIGH)
                    .apply {
                        description = "Brief reminders at five-minute active screen-time milestones"
                        setSound(lanternSound, notificationAudio)
                    },
                NotificationChannel(APP_CHANNEL, "Individual app awareness", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Private usage context for the current app" },
                NotificationChannel(TASK_CHANNEL, "Task timers", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply {
                        description = "Running and elapsed task timers"
                        enableVibration(true)
                        vibrationPattern = TASK_EXPIRY_PATTERN
                    },
                NotificationChannel(FOLLOW_UP_CHANNEL, "Task follow-ups", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Optional follow-ups for unfinished tasks" },
                NotificationChannel(REWARD_CHANNEL, "Weekly recaps", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Optional weekly celebrations and achievements" },
                NotificationChannel(RADAR_CHANNEL, "Habit radar", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Quiet check-ins for hopping, empty pickups, scroll bouts, and bedtime drift" },
            )
        )
    }

    fun canPostScreen(): Boolean = canPost(SCREEN_CHANNEL)
    fun canPostApp(): Boolean = canPost(APP_CHANNEL)
    fun canPostTask(): Boolean = canPost(TASK_CHANNEL)
    fun canPostFollowUp(): Boolean = canPost(FOLLOW_UP_CHANNEL)
    fun canPostWeekly(): Boolean = canPost(REWARD_CHANNEL)
    fun canPostRadar(): Boolean = canPost(RADAR_CHANNEL)
    fun screenChannelEnabled(): Boolean = channelEnabled(SCREEN_CHANNEL)
    fun appChannelEnabled(): Boolean = channelEnabled(APP_CHANNEL)

    fun screen(title: String, body: String, token: String, art: Bitmap?): Boolean {
        val remoteInput = RemoteInput.Builder(Delivery.REPLY_KEY).setLabel("Type your task…").build()
        val reply = NotificationCompat.Action.Builder(
            0, "Add task", Delivery.pending(context, Delivery.REPLY, token, reply = true),
        ).addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()
        val notification = builder(SCREEN_CHANNEL, title, body)
            .setSubText("IRL • Screen time")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setDeleteIntent(Delivery.pending(context, Delivery.DISMISS_OVERALL, token))
            .addAction(reply)
            .withArt(art, body)
        return post(SCREEN_TAG, SCREEN_CHANNEL, notification.build())
    }

    fun appAwareness(
        title: String,
        body: String,
        icon: Drawable?,
        tagToken: String,
        art: Bitmap?,
        boutSummary: String? = null,
    ): Boolean {
        val fullBody = if (boutSummary != null) "$boutSummary\n$body" else body
        val notification = builder(APP_CHANNEL, title, fullBody)
            .setSubText("IRL · App awareness")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setDeleteIntent(Delivery.pending(context, Delivery.DISMISS_APP, tagToken))
            .withArt(art, fullBody)
        icon?.let { notification.setLargeIcon(renderIcon(it)) }
        return post(APP_TAG, APP_CHANNEL, notification.build(), APP_NOTIFICATION_ID)
    }

    fun radarHint(
        feedbackId: String,
        pattern: RadarPattern,
        variantKey: String,
        title: String,
        body: String,
        silent: Boolean,
    ): Boolean {
        val notification = builder(RADAR_CHANNEL, title, body)
            .setSubText("IRL · Habit radar")
            .setSilent(silent)
            .setAutoCancel(true)
            .setTimeoutAfter(TimeUnit.MINUTES.toMillis(20))
            .addAction(
                0,
                "Helpful",
                Delivery.radarFeedbackPending(context, feedbackId, pattern, variantKey, helpful = true),
            )
            .addAction(
                0,
                "Less like this",
                Delivery.radarFeedbackPending(context, feedbackId, pattern, variantKey, helpful = false),
            )
            .build()
        return post(RADAR_TAG, RADAR_CHANNEL, notification, RADAR_NOTIFICATION_ID)
    }

    fun clearRadarHint() { manager?.cancel(RADAR_TAG, RADAR_NOTIFICATION_ID) }

    fun screenMilestone(title: String, body: String, art: Bitmap?, silent: Boolean = false): Boolean = post(
        SCREEN_MILESTONE_TAG, SCREEN_MILESTONE_CHANNEL,
        builder(SCREEN_MILESTONE_CHANNEL, title, body)
            .setSubText("IRL • Screen time")
            .setSilent(silent)
            .setTimeoutAfter(10_000L)
            .withArt(art, body)
            .build(),
    )

    fun draft(task: Task, body: String = "How much time would you like?", art: Bitmap? = null): Boolean {
        val channel = if (canPostTask()) TASK_CHANNEL else SCREEN_CHANNEL
        val builder = builder(channel, task.title, body, taskPage = true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setDeleteIntent(Delivery.pending(context, Delivery.DISMISS_DRAFT, task.id))
            .setTimeoutAfter(TimeUnit.HOURS.toMillis(24))
            .withArt(art, body)
        NOTIFICATION_DURATIONS.forEach { minutes ->
            builder.addAction(0, "$minutes min", Delivery.pending(context, Delivery.START, task.id, minutes))
        }
        return post(DRAFT_TAG, channel, builder.build())
    }

    fun task(
        task: Task,
        body: String,
        fingerprint: String,
        silent: Boolean,
        followUp: Boolean = false,
        art: Bitmap? = null,
        hapticsEnabled: Boolean = true,
    ): Boolean {
        val channel = if (followUp) FOLLOW_UP_CHANNEL else TASK_CHANNEL
        val running = task.status == TaskStatus.ACTIVE && task.dueAt != null
        val elapsed = task.status == TaskStatus.ELAPSED
        val dismiss = if (running) Delivery.DISMISS_ACTIVE_TASK else Delivery.DISMISS
        val builder = builder(channel, task.title, body, taskPage = true)
            .setOnlyAlertOnce(silent)
            .setSilent(silent)
            .setSubText(if (elapsed) "Time elapsed" else "Task timer")
            .setDeleteIntent(Delivery.pending(context, dismiss, task.id))
            .apply {
                if (elapsed) {
                    addAction(0, "Done · Screen off", Delivery.pending(context, Delivery.COMPLETE_AND_LOCK, task.id))
                    addAction(0, "+5 min", Delivery.pending(context, Delivery.EXTEND, task.id))
                } else {
                    addAction(0, "Mark done", Delivery.pending(context, Delivery.COMPLETE, task.id))
                }
            }
            .addAction(0, "Cancel", Delivery.pending(context, Delivery.CANCEL, task.id))
            .withArt(art, body)
        if (elapsed && !silent && hapticsEnabled && channelVibrates(channel)) {
            builder.setVibrate(TASK_EXPIRY_PATTERN)
        }
        if (running) {
            builder.setWhen(checkNotNull(task.dueAt))
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
        }
        val notification = builder.build().apply { extras.putString(FINGERPRINT, fingerprint) }
        val posted = post(taskTag(task.id), channel, notification)
        if (posted && elapsed && !silent && hapticsEnabled && !followUp) {
            triggerFallbackExpiryPulsesIfUpgradedChannel()
        }
        return posted
    }

    private fun channelVibrates(channel: String): Boolean {
        val ch = manager?.getNotificationChannel(channel) ?: return false
        return ch.importance != NotificationManager.IMPORTANCE_NONE && ch.shouldVibrate()
    }

    /**
     * Android keeps a NotificationChannel's vibrationPattern immutable across app upgrades.
     * If an upgraded install created `task_timers` before 2.0 without our 5-pulse pattern, emit the
     * exact single non-repeating 5-pulse waveform while strictly honoring channel, DND and ringer state.
     */
    private fun triggerFallbackExpiryPulsesIfUpgradedChannel() {
        val channel = manager?.getNotificationChannel(TASK_CHANNEL) ?: return
        if (channel.importance == NotificationManager.IMPORTANCE_NONE || !channel.shouldVibrate()) return
        if (channel.vibrationPattern?.contentEquals(TASK_EXPIRY_PATTERN) == true) return
        val filter = manager.currentInterruptionFilter
        if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
        ) return
        val audio = context.getSystemService(AudioManager::class.java)
        if (audio?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            vibrator.vibrate(VibrationEffect.createWaveform(TASK_EXPIRY_PATTERN, -1))
        }
    }

    fun weekly(title: String, body: String, art: Bitmap? = null): Boolean =
        post(WEEKLY_TAG, REWARD_CHANNEL, builder(REWARD_CHANNEL, title, body).withArt(art, body).build())

    fun taskCompleted(title: String, body: String, art: Bitmap?): Boolean =
        post(
            COMPLETION_TAG, TASK_CHANNEL,
            builder(TASK_CHANNEL, title, body, taskPage = true)
                .setSilent(true).setTimeoutAfter(TimeUnit.MINUTES.toMillis(5)).withArt(art, body).build(),
        )

    fun currentTaskFingerprint(id: String): String? = active()
        .firstOrNull { it.tag == taskTag(id) }
        ?.notification?.extras?.getString(FINGERPRINT)

    fun hasDraft(): Boolean = active().any { it.tag == DRAFT_TAG }
    fun hasScreen(): Boolean = active().any { it.tag == SCREEN_TAG }
    fun hasApp(): Boolean = active().any { it.tag == APP_TAG }

    fun clearObsoleteTasks(keep: Set<String>) {
        val keepTags = keep.mapTo(mutableSetOf(), ::taskTag)
        active().filter { it.tag?.startsWith(TASK_PREFIX) == true && it.tag !in keepTags }
            .forEach { manager?.cancel(it.tag, NOTIFICATION_ID) }
    }

    fun clearScreen() { manager?.cancel(SCREEN_TAG, NOTIFICATION_ID) }
    fun clearScreenMilestone() { manager?.cancel(SCREEN_MILESTONE_TAG, NOTIFICATION_ID) }
    fun clearApp() { manager?.cancel(APP_TAG, APP_NOTIFICATION_ID) }
    fun clearDraft() { manager?.cancel(DRAFT_TAG, NOTIFICATION_ID) }
    fun clearTask(id: String) { manager?.cancel(taskTag(id), NOTIFICATION_ID) }
    fun clearWeekly() { manager?.cancel(WEEKLY_TAG, NOTIFICATION_ID) }
    fun clearAll() { manager?.cancelAll() }

    private fun builder(channel: String, title: String, body: String, taskPage: Boolean = false) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.irl_notification_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(taskPage))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(false)
            .setShowWhen(false)

    private fun openApp(taskPage: Boolean): PendingIntent {
        val activity = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (taskPage) putExtra("irl_destination", "tasks")
        }
        return PendingIntent.getActivity(context, if (taskPage) 2 else 1, activity,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun canPost(channel: String): Boolean = access.canNotify() && channelEnabled(channel)

    private fun channelEnabled(channel: String): Boolean =
        (manager?.getNotificationChannel(channel)?.importance ?: NotificationManager.IMPORTANCE_NONE) !=
        NotificationManager.IMPORTANCE_NONE

    private fun post(tag: String, channel: String, notification: Notification, id: Int = NOTIFICATION_ID): Boolean {
        if (!canPost(channel)) return false
        return try {
            manager?.notify(tag, id, notification) ?: return false
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun active() = manager?.activeNotifications.orEmpty()

    private fun NotificationCompat.Builder.withArt(art: Bitmap?, body: String): NotificationCompat.Builder = apply {
        art?.let { bitmap ->
            setStyle(NotificationCompat.BigPictureStyle().bigPicture(bitmap).setSummaryText(body))
        }
    }

    private fun renderIcon(drawable: Drawable): Bitmap =
        createBitmap(96, 96).also { bitmap ->
            drawable.setBounds(0, 0, bitmap.width, bitmap.height)
            drawable.draw(Canvas(bitmap))
        }

    private fun taskTag(id: String) = TASK_PREFIX + id

    internal companion object {
        const val SCREEN_CHANNEL = "screen_time"
        const val SCREEN_MILESTONE_CHANNEL = "screen_time_popups"
        const val APP_CHANNEL = "app_awareness"
        const val TASK_CHANNEL = "task_timers"
        const val FOLLOW_UP_CHANNEL = "task_follow_ups"
        const val REWARD_CHANNEL = "weekly_rewards"
        const val RADAR_CHANNEL = "radar_checkins"
        const val SCREEN_TAG = "screen"
        const val SCREEN_MILESTONE_TAG = "screen_milestone"
        const val APP_TAG = "app_awareness"
        const val RADAR_TAG = "radar_hint"
        const val DRAFT_TAG = "draft"
        const val WEEKLY_TAG = "weekly"
        const val COMPLETION_TAG = "task_completed"
        const val TASK_PREFIX = "task/"
        const val NOTIFICATION_ID = 1
        const val APP_NOTIFICATION_ID = 2
        const val RADAR_NOTIFICATION_ID = 3
        const val FINGERPRINT = "com.irl.app.task.fingerprint"
        val TASK_EXPIRY_PATTERN = longArrayOf(0L, 30L, 70L, 30L, 70L, 30L, 70L, 30L, 70L, 30L)
    }
}
