package com.irl.app.platform

import java.util.Locale

/**
 * Supported short-video feeds. View-id and class tokens are intentionally tied to the viewer
 * containers, so scrolling the home feed is never counted as a reel.
 */
enum class ReelsApp(
    val packageName: String,
    val label: String,
    val shortLabel: String,
    internal val viewerTokens: Set<String>,
) {
    INSTAGRAM(
        "com.instagram.android",
        "Instagram Reels",
        "IG",
        setOf(
            "clips_viewer", "reel_viewer", "reels_viewer", "clips_media",
            "reel_pager", "reels_pager", "clips_pager", "reel_root", "reels_root",
        ),
    ),
    YOUTUBE(
        "com.google.android.youtube",
        "YouTube Shorts",
        "YT",
        setOf(
            "reel_recycler", "reel_player", "reel_watch", "shorts_player",
            "reel_scrubber", "reel_metadata", "reel_engagement", "shorts_root",
        ),
    ),
    FACEBOOK(
        "com.facebook.katana",
        "Facebook Reels",
        "FB",
        setOf(
            "reel_viewer", "reels_viewer", "reel_feed", "reel_list",
            "clips_viewer", "reel_root", "reels_pager", "reel_pager",
        ),
    ),
    SNAPCHAT(
        "com.snapchat.android",
        "Snapchat Spotlight",
        "SC",
        setOf(
            "spotlight", "story_viewer", "story_root", "reel_viewer", "reels_viewer", "story_pager",
        ),
    );

    companion object {
        fun fromPackage(packageName: String?): ReelsApp? =
            entries.firstOrNull { it.packageName == packageName }

        val defaultPackages: Set<String> = entries.mapTo(mutableSetOf()) { it.packageName }
    }
}

internal object ReelsDetector {
    /** A single swipe often emits several scroll events; gaps longer than this start a new swipe. */
    const val SCROLL_BURST_GAP_MS = 200L
    const val ENTER_DEBOUNCE_MS = 2_000L

    /** Ignore small drags that will snap back to the same reel; a real page change travels much farther. */
    const val MIN_SCROLL_DELTA = 240

    /** Tokens are lowercase view ids and class names collected from the active app window. */
    fun isReelsContext(app: ReelsApp, tokens: Set<String>): Boolean {
        if (tokens.isEmpty()) return false
        return tokens.any { raw ->
            val token = raw.lowercase(Locale.ROOT)
            app.viewerTokens.any(token::contains)
        }
    }

    fun isNextReelScroll(scrollDeltaY: Int, fromIndex: Int = -1, toIndex: Int = -1): Boolean =
        scrollDeltaY > 0 || (fromIndex >= 0 && toIndex > fromIndex)

    /**
     * Only the vertical feed pager should move the count. Scrolling comments, captions or a
     * profile sheet inside the same app must not be mistaken for a new reel.
     */
    fun isReelScrollSource(app: ReelsApp, className: String): Boolean {
        val name = className.lowercase(Locale.ROOT)
        return when (app) {
            ReelsApp.INSTAGRAM -> name.contains("viewpager")
            ReelsApp.YOUTUBE -> name.contains("recyclerview") || name.contains("viewpager")
            ReelsApp.FACEBOOK -> name.contains("recyclerview") || name.contains("viewpager")
            ReelsApp.SNAPCHAT -> name.contains("recyclerview") || name.contains("viewpager")
        }
    }

    fun shouldCountEntering(
        now: Long,
        lastEnteredAt: Long,
        debounceMs: Long = ENTER_DEBOUNCE_MS,
    ): Boolean = lastEnteredAt <= 0L || now - lastEnteredAt >= debounceMs
}

/**
 * Accumulates one swipe's scroll events into a burst and counts at most one reel when the burst
 * travels far enough. Keeping bursts separate lets fast flicks count while ignoring the handful
 * of scroll events a single drag emits.
 */
internal data class ReelsScrollState(
    val burstDelta: Int = 0,
    val lastEventAt: Long = 0L,
    val burstCounted: Boolean = false,
) {
    fun onReelScroll(
        now: Long,
        scrollDeltaY: Int,
        fromIndex: Int = -1,
        toIndex: Int = -1,
    ): ScrollOutcome {
        if (now <= 0L) return ScrollOutcome(this, false)
        val newBurst = lastEventAt <= 0L || now - lastEventAt > ReelsDetector.SCROLL_BURST_GAP_MS
        if (scrollDeltaY < 0) {
            // Swiping back to the previous reel closes any burst and never counts.
            return ScrollOutcome(
                copy(burstDelta = 0, lastEventAt = now, burstCounted = true),
                counted = false,
            )
        }
        if (scrollDeltaY == 0 && !(fromIndex >= 0 && toIndex > fromIndex)) {
            return ScrollOutcome(this, counted = false)
        }
        var delta = (if (newBurst) 0 else burstDelta) + scrollDeltaY.coerceAtLeast(0)
        delta = delta.coerceAtMost(1_000_000)
        var counted = if (newBurst) false else burstCounted
        var didCount = false
        val forwardPage = fromIndex >= 0 && toIndex > fromIndex
        if (!counted && (delta >= ReelsDetector.MIN_SCROLL_DELTA || (scrollDeltaY == 0 && forwardPage))) {
            counted = true
            didCount = true
        }
        return ScrollOutcome(
            copy(burstDelta = delta, lastEventAt = now, burstCounted = counted),
            counted = didCount,
        )
    }
}

internal data class ScrollOutcome(val state: ReelsScrollState, val counted: Boolean)

internal object ReelsQuota {
    const val DEFAULT_DAILY_LIMIT = 20
    const val BONUS_STEP = 5
    const val MIN_LIMIT = 0
    const val MAX_LIMIT = 500
    const val STANDARD_DAILY_USES = 5
    const val HIGH_RANK_DAILY_USES = 10
    const val MAX_CATCHUP_DAYS = 30

    fun normalizeLimit(limit: Int): Int = limit.coerceIn(MIN_LIMIT, MAX_LIMIT)

    fun dailyUsesForRank(tierName: String?): Int =
        if (tierName == "Immortal" || tierName == "IRL Legend") HIGH_RANK_DAILY_USES else STANDARD_DAILY_USES
}

internal data class ReelsUsesAdvanceResult(
    val usesRemaining: Int,
    val lastGrantDate: String,
    val dirty: Boolean,
)

/**
 * Pure rules for stackable daily extra-timer uses ("Watch 5 more").
 * - First initialization starts with [dailyGrant] uses.
 * - Each new local calendar day adds [dailyGrant] uses (capped at [ReelsQuota.MAX_CATCHUP_DAYS]).
 * - Unused uses never expire and stack indefinitely.
 * - Clock rollbacks never reduce uses or pull [lastGrantDate] backward.
 */
internal object ReelsUsesRules {
    fun normalizeGrant(raw: Int): Int =
        if (raw == ReelsQuota.HIGH_RANK_DAILY_USES) raw else ReelsQuota.STANDARD_DAILY_USES

    fun advance(
        today: java.time.LocalDate,
        storedUses: Int,
        dailyGrant: Int,
        initialized: Boolean,
        lastGrantDateStr: String?,
    ): ReelsUsesAdvanceResult {
        val safeUses = storedUses.coerceAtLeast(0)
        val grant = normalizeGrant(dailyGrant)
        val todayStr = today.toString()
        if (!initialized || lastGrantDateStr == null) {
            return ReelsUsesAdvanceResult(
                usesRemaining = maxOf(safeUses, grant),
                lastGrantDate = todayStr,
                dirty = true,
            )
        }
        val lastGrantDate = runCatching { java.time.LocalDate.parse(lastGrantDateStr) }.getOrNull()
            ?: return ReelsUsesAdvanceResult(
                usesRemaining = maxOf(safeUses, grant),
                lastGrantDate = todayStr,
                dirty = true,
            )
        return when {
            today.isAfter(lastGrantDate) -> {
                val daysElapsed = java.time.temporal.ChronoUnit.DAYS.between(lastGrantDate, today)
                    .coerceIn(1L, ReelsQuota.MAX_CATCHUP_DAYS.toLong())
                    .toInt()
                ReelsUsesAdvanceResult(
                    usesRemaining = safeUses + grant * daysElapsed,
                    lastGrantDate = todayStr,
                    dirty = true,
                )
            }
            else -> ReelsUsesAdvanceResult(
                usesRemaining = safeUses,
                lastGrantDate = lastGrantDateStr,
                dirty = false,
            )
        }
    }

    fun applyRankUpgrade(
        current: ReelsDailyState,
        targetTierName: String,
    ): ReelsDailyState {
        val targetGrant = ReelsQuota.dailyUsesForRank(targetTierName)
        if (targetGrant == current.dailyUsesGrant) return current
        val bonusUpgrade = if (targetGrant > current.dailyUsesGrant) targetGrant - current.dailyUsesGrant else 0
        return current.copy(
            dailyUsesGrant = targetGrant,
            usesRemaining = current.usesRemaining + bonusUpgrade,
        )
    }

    fun consumeUse(
        current: ReelsDailyState,
        extra: Int = ReelsQuota.BONUS_STEP,
    ): ReelsDailyState? {
        if (current.usesRemaining <= 0) return null
        val safeExtra = extra.coerceAtLeast(0)
        return current.copy(
            usesRemaining = current.usesRemaining - 1,
            bonus = (current.bonus + safeExtra).coerceAtMost(ReelsQuota.MAX_LIMIT),
        )
    }
}

data class ReelsDailyState(
    val date: String,
    val count: Int = 0,
    val bonus: Int = 0,
    val usesRemaining: Int = ReelsQuota.STANDARD_DAILY_USES,
    val dailyUsesGrant: Int = ReelsQuota.STANDARD_DAILY_USES,
    val degradedToday: Boolean = false,
) {
    /** Zero (or negative) disables the limit. Bonus reels extend today's cap. */
    fun effectiveLimit(limit: Int): Int? =
        if (limit <= 0) null else limit + bonus.coerceAtLeast(0)

    fun remaining(limit: Int): Int? = effectiveLimit(limit)?.let { (it - count).coerceAtLeast(0) }

    fun isAtLimit(limit: Int): Boolean = effectiveLimit(limit)?.let { count >= it } == true

    fun canUseExtra(): Boolean = usesRemaining > 0
}

/** Progressive Rio fatigue state inside the floating pill, widgets, and Reels settings. */
internal enum class ReelsMood(val label: String, val accentHex: Long) {
    FRESH("Fresh", 0xFFDBFFF8),
    TIRED("Tired", 0xFFF59E0B),
    STRAINED("Strained", 0xFFFB923C),
    BURNT_OUT("Burnt out", 0xFFF87171);

    companion object {
        fun fromCount(count: Int, degradedToday: Boolean = false): ReelsMood = when {
            degradedToday || count >= 30 -> BURNT_OUT
            count >= 15 -> STRAINED
            count >= 5 -> TIRED
            else -> FRESH
        }
    }
}
