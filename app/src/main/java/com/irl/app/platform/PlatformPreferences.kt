package com.irl.app.platform

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.irl.app.data.DailyUsage

internal val Context.deliveryPreferences by preferencesDataStore("irl_delivery")

internal object DeliveryKeys {
    val zone = stringPreferencesKey("usage_zone")
    val lastUsageAt = longPreferencesKey("usage_sample")
    private val prefixDate = stringPreferencesKey("usage_prefix_date")
    private val prefixZone = stringPreferencesKey("usage_prefix_zone")
    private val prefixSegmentStart = longPreferencesKey("usage_prefix_segment")
    private val prefixTotal = longPreferencesKey("usage_prefix_total")
    private val prefixEligible = longPreferencesKey("usage_prefix_eligible")
    private val prefixRevision = longPreferencesKey("usage_prefix_revision")
    val replyToken = stringPreferencesKey("reply_token")
    val dismissedDraft = stringPreferencesKey("draft_dismissed")
    val alarmIds = stringSetPreferencesKey("alarm_ids")
    val awarenessActivation = longPreferencesKey("awareness_activation")
    val awarenessDay = stringPreferencesKey("usage_notification_day_zone")
    val dayCoverageKnown = booleanPreferencesKey("usage_notification_day_complete")
    val checkedHistoricalUsage = booleanPreferencesKey("checked_historical_usage_bounds")
    val awarenessCoverage = longPreferencesKey("awareness_coverage")
    val awarenessClosedUntil = longPreferencesKey("awareness_closed_until")
    val awarenessClosedTotal = longPreferencesKey("awareness_closed_total")
    val awarenessSampleTotal = longPreferencesKey("awareness_sample_total")
    val overallMilestone = longPreferencesKey("awareness_overall_milestone")
    val overallDismissed = longPreferencesKey("awareness_overall_dismissed")
    val overallNotificationToken = stringPreferencesKey("awareness_overall_token")
    val overallPublishedAt = longPreferencesKey("awareness_overall_published_at")
    val overallDismissedAt = longPreferencesKey("awareness_overall_dismissed_at")
    val overallDisplayedToday = longPreferencesKey("awareness_overall_displayed_today")
    val appDismissedAt = longPreferencesKey("awareness_app_dismissed_at")
    val overallStyle = stringPreferencesKey("awareness_overall_style")
    val overallScope = stringPreferencesKey("awareness_overall_scope")
    val appNoticePackage = stringPreferencesKey("awareness_app_package")
    val appNoticeBucket = longPreferencesKey("awareness_app_bucket")
    val appNoticeVisit = longPreferencesKey("awareness_app_visit")
    val appNoticeAt = longPreferencesKey("awareness_app_at")
    val appNoticeToken = stringPreferencesKey("awareness_app_token")
    val appNoticeStyle = stringPreferencesKey("awareness_app_style")
    val appNoticeDismissed = booleanPreferencesKey("awareness_app_dismissed")
    private val appDismissalBuckets = stringSetPreferencesKey("awareness_app_dismissal_buckets")
    val recentImages = stringPreferencesKey("recent_notification_image_ids")
    val lastLoopPrompt = longPreferencesKey("last_loop_prompt_at")
    val pendingWeek = stringPreferencesKey("weekly_pending_period")
    val pendingWeekAt = longPreferencesKey("weekly_pending_at")
    val pendingXp = intPreferencesKey("weekly_pending_xp")
    val lastCelebratedWeek = stringPreferencesKey("weekly_celebrated_period")
    val lastGlobalHeadsUpAt = longPreferencesKey("radar_last_heads_up_at")
    val lastRadarPingPongAt = longPreferencesKey("radar_last_ping_pong_at")
    val lastRadarEmptyPickupAt = longPreferencesKey("radar_last_empty_pickup_at")
    val lastRadarScrollBoutAt = longPreferencesKey("radar_last_scroll_bout_at")
    val lastRadarBedtimeNight = stringPreferencesKey("radar_last_bedtime_night")
    val appBoutSummary = stringPreferencesKey("awareness_app_bout_summary")

    fun rotation(event: MessageEvent) = intPreferencesKey("copy_" + event.name.lowercase())

    fun storePrefix(prefs: MutablePreferences, start: Long, earlier: DailyUsage?) {
        if (earlier == null) {
            prefs.remove(prefixSegmentStart)
            prefs.remove(prefixDate)
            prefs.remove(prefixZone)
            prefs.remove(prefixTotal)
            prefs.remove(prefixEligible)
            prefs.remove(prefixRevision)
            return
        }
        prefs[prefixSegmentStart] = start
        prefs[prefixDate] = earlier.date
        prefs[prefixZone] = earlier.zoneId
        prefs[prefixTotal] = earlier.totalMillis
        prefs[prefixEligible] = earlier.eligibleMillis
        prefs[prefixRevision] = earlier.exclusionRevision
    }

    fun findPrefix(prefs: Preferences, start: Long, date: String, zone: String): UsageCoveragePrefix? {
        if (prefs[prefixSegmentStart] != start || prefs[prefixDate] != date || prefs[prefixZone] != zone) return null
        return UsageCoveragePrefix(
            prefs[prefixTotal] ?: return null,
            prefs[prefixEligible] ?: return null,
            prefs[prefixRevision] ?: return null,
        )
    }

    fun removeOldReminders(prefs: MutablePreferences) {
        listOf("screen_at", "screen_usage_bucket", "screen_continuous_start", "screen_continuous_bucket", "reply_at")
            .forEach { prefs.remove(longPreferencesKey(it)) }
        prefs.remove(stringPreferencesKey("screen_date"))
        prefs.remove(intPreferencesKey("screen_count"))
        prefs.remove(booleanPreferencesKey("screen_goal_sent"))
    }

    fun beginAwarenessDay(prefs: MutablePreferences, scope: String) {
        if (prefs[awarenessDay] == scope) return
        clearAwareness(prefs)
        prefs[awarenessDay] = scope
    }

    fun pauseAwareness(prefs: MutablePreferences) {
        val scope = prefs[awarenessDay]
        val measured = prefs[awarenessSampleTotal]
        clearAwareness(prefs)
        if (scope != null && measured != null) {
            prefs[awarenessDay] = scope
            prefs[awarenessSampleTotal] = measured
        }
    }

    fun clearAppNotice(prefs: MutablePreferences) {
        prefs.remove(appNoticePackage)
        prefs.remove(appNoticeBucket)
        prefs.remove(appNoticeVisit)
        prefs.remove(appNoticeAt)
        prefs.remove(appNoticeToken)
        prefs.remove(appNoticeStyle)
        prefs.remove(appNoticeDismissed)
        prefs.remove(appDismissalBuckets)
    }

    fun recordAppDismissal(prefs: MutablePreferences, date: String) {
        val packageName = prefs[appNoticePackage] ?: return
        val bucket = prefs[appNoticeBucket] ?: return
        val prefix = "$date|$packageName|"
        val otherApps = prefs[appDismissalBuckets].orEmpty().filter {
            it.startsWith("$date|") && !it.startsWith(prefix)
        }
        prefs[appDismissalBuckets] = (otherApps.take(31) + "$prefix$bucket").toSet()
    }

    fun dismissedAppBucket(prefs: Preferences, date: String, packageName: String): Long? {
        val prefix = "$date|$packageName|"
        return prefs[appDismissalBuckets].orEmpty().firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)?.toLongOrNull()
    }

    fun clearAwareness(prefs: MutablePreferences) {
        prefs.remove(awarenessDay)
        prefs.remove(dayCoverageKnown)
        prefs.remove(awarenessActivation)
        prefs.remove(replyToken)
        prefs.remove(awarenessCoverage)
        prefs.remove(awarenessClosedUntil)
        prefs.remove(awarenessClosedTotal)
        prefs.remove(awarenessSampleTotal)
        prefs.remove(overallMilestone)
        prefs.remove(overallDismissed)
        prefs.remove(overallNotificationToken)
        prefs.remove(overallPublishedAt)
        prefs.remove(overallDismissedAt)
        prefs.remove(longPreferencesKey("awareness_overall_restored_bucket"))
        prefs.remove(overallDisplayedToday)
        prefs.remove(appDismissedAt)
        prefs.remove(overallStyle)
        prefs.remove(overallScope)
        clearAppNotice(prefs)
    }

    fun appHistory(prefs: Preferences) =
        AppNoticeHistory(
            packageName = prefs[appNoticePackage],
            usageBucket = prefs[appNoticeBucket] ?: -1L,
            visitStart = prefs[appNoticeVisit] ?: 0L,
            postedAt = prefs[appNoticeAt] ?: 0L,
        )
}
