package com.irl.app.platform

import android.content.Context
import android.content.SharedPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Local per-day Reels tally plus stackable daily extra-timer uses.
 * - `count` and `bonus` reset every local calendar day at midnight.
 * - `usesRemaining` never expires; each new calendar day adds +5 uses (+10 for Immortal / IRL Legend).
 */
internal class ReelsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(now: Long = System.currentTimeMillis()): ReelsDailyState {
        val today = localDateOf(now)
        val todayStr = today.toString()
        val grant = ReelsUsesRules.normalizeGrant(prefs.getInt(KEY_DAILY_GRANT, ReelsQuota.STANDARD_DAILY_USES))

        val storedDate = prefs.getString(KEY_DATE, null)
        var count = prefs.getInt(KEY_COUNT, 0).coerceAtLeast(0)
        var bonus = prefs.getInt(KEY_BONUS, 0).coerceAtLeast(0)
        var degraded = prefs.getBoolean(KEY_DEGRADED, false)
        val advanced = ReelsUsesRules.advance(
            today = today,
            storedUses = prefs.getInt(KEY_USES, 0),
            dailyGrant = grant,
            initialized = prefs.getBoolean(KEY_USES_INIT, false),
            lastGrantDateStr = prefs.getString(KEY_USES_DATE, null),
        )
        var dirty = advanced.dirty

        if (storedDate != todayStr) {
            count = 0
            bonus = 0
            degraded = false
            dirty = true
        }

        val state = ReelsDailyState(
            date = todayStr,
            count = count,
            bonus = bonus,
            usesRemaining = advanced.usesRemaining,
            dailyUsesGrant = grant,
            degradedToday = degraded,
        )
        if (dirty) write(state, advanced.lastGrantDate)
        return state
    }

    fun updateRankTier(tierName: String, now: Long = System.currentTimeMillis()) {
        val targetGrant = ReelsQuota.dailyUsesForRank(tierName)
        val currentGrant = prefs.getInt(KEY_DAILY_GRANT, ReelsQuota.STANDARD_DAILY_USES)
        if (targetGrant == currentGrant) return
        val current = read(now)
        val updated = ReelsUsesRules.applyRankUpgrade(current, tierName)
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        write(updated, storedGrantDate)
    }

    fun increment(now: Long = System.currentTimeMillis()): ReelsDailyState {
        val current = read(now)
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        return current.copy(count = current.count + 1).also { write(it, storedGrantDate) }
    }

    /** Consumes 1 stackable use to grant [extra] bonus reels for today. Returns null if 0 uses left. */
    fun consumeUseForBonus(
        extra: Int = ReelsQuota.BONUS_STEP,
        now: Long = System.currentTimeMillis(),
    ): ReelsDailyState? {
        val current = read(now)
        val updated = ReelsUsesRules.consumeUse(current, extra) ?: return null
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        write(updated, storedGrantDate)
        return updated
    }

    fun addBonus(extra: Int = ReelsQuota.BONUS_STEP, now: Long = System.currentTimeMillis()): ReelsDailyState {
        val current = read(now)
        val safeExtra = extra.coerceAtLeast(0)
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        return current.copy(bonus = (current.bonus + safeExtra).coerceAtMost(ReelsQuota.MAX_LIMIT))
            .also { write(it, storedGrantDate) }
    }

    /** Resets only today's reel count & bonus while keeping stacked daily uses intact. */
    fun reset(now: Long = System.currentTimeMillis()): ReelsDailyState {
        val current = read(now)
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        val reset = current.copy(count = 0, bonus = 0, degradedToday = false)
        write(reset, storedGrantDate)
        return reset
    }

    fun markDegraded(now: Long = System.currentTimeMillis()): ReelsDailyState {
        val current = read(now)
        if (current.degradedToday) return current
        val storedGrantDate = prefs.getString(KEY_USES_DATE, current.date) ?: current.date
        return current.copy(degradedToday = true).also { write(it, storedGrantDate) }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun write(state: ReelsDailyState, grantDate: String) {
        prefs.edit()
            .putString(KEY_DATE, state.date)
            .putInt(KEY_COUNT, state.count.coerceAtLeast(0))
            .putInt(KEY_BONUS, state.bonus.coerceAtLeast(0))
            .putInt(KEY_USES, state.usesRemaining.coerceAtLeast(0))
            .putInt(KEY_DAILY_GRANT, state.dailyUsesGrant)
            .putString(KEY_USES_DATE, grantDate)
            .putBoolean(KEY_USES_INIT, true)
            .putBoolean(KEY_DEGRADED, state.degradedToday)
            .apply()
    }

    private fun localDateOf(now: Long): LocalDate =
        Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()

    companion object {
        const val PREFS_NAME = "irl_reels"
        private const val KEY_DATE = "date"
        private const val KEY_COUNT = "count"
        private const val KEY_BONUS = "bonus"
        private const val KEY_USES = "uses_remaining"
        private const val KEY_DAILY_GRANT = "daily_uses_grant"
        private const val KEY_USES_DATE = "uses_last_grant_date"
        private const val KEY_USES_INIT = "uses_initialized"
        private const val KEY_DEGRADED = "degraded_today"
    }
}
