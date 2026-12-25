package com.irl.app.platform

import com.irl.app.data.IrlSpace

internal object AwarenessArbiter {
    const val GLOBAL_HEADS_UP_COOLDOWN_MILLIS = 10 * 60_000L
    const val PING_PONG_COOLDOWN_MILLIS = 30 * 60_000L
    const val EMPTY_PICKUP_COOLDOWN_MILLIS = 90 * 60_000L
    const val SCROLL_BOUT_COOLDOWN_MILLIS = 45 * 60_000L

    data class History(
        val lastHeadsUpAt: Long = 0L,
        val lastPingPongAt: Long = 0L,
        val lastEmptyPickupAt: Long = 0L,
        val lastScrollBoutAt: Long = 0L,
        val lastBedtimeNightKey: String? = null,
    )

    fun canEmitHeadsUp(now: Long, history: History): Boolean =
        history.lastHeadsUpAt <= 0L || now - history.lastHeadsUpAt >= GLOBAL_HEADS_UP_COOLDOWN_MILLIS

    fun shouldSoftenRoutineMilestone(space: IrlSpace): Boolean = space == IrlSpace.DEEP_FOCUS

    fun approveRadarCue(
        candidate: RadarCueCandidate?,
        now: Long,
        history: History,
    ): RadarCueCandidate? {
        if (candidate == null) return null
        if (!canEmitHeadsUp(now, history)) return null
        val allowed = when (candidate.pattern) {
            RadarPattern.PING_PONG ->
                history.lastPingPongAt <= 0L || now - history.lastPingPongAt >= PING_PONG_COOLDOWN_MILLIS
            RadarPattern.EMPTY_PICKUP ->
                history.lastEmptyPickupAt <= 0L || now - history.lastEmptyPickupAt >= EMPTY_PICKUP_COOLDOWN_MILLIS
            RadarPattern.SCROLL_BOUT ->
                history.lastScrollBoutAt <= 0L || now - history.lastScrollBoutAt >= SCROLL_BOUT_COOLDOWN_MILLIS
            RadarPattern.BEDTIME ->
                candidate.bedtimeNightKey != null && candidate.bedtimeNightKey != history.lastBedtimeNightKey
        }
        return candidate.takeIf { allowed }
    }
}
