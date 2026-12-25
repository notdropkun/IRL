package com.irl.app.platform

import android.content.Context
import android.content.SharedPreferences

/**
 * Local storage for the active Phone Gate session. The accessibility service, the gate activity
 * and the main app all read the same tiny preference file, so sessions survive process death.
 */
internal class PhoneGateStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): PhoneGateSession? {
        val startedAt = prefs.getLong(KEY_STARTED_AT, 0L)
        val endsAt = prefs.getLong(KEY_ENDS_AT, 0L)
        if (startedAt <= 0L || endsAt < startedAt) return null
        val topic = PhoneGateTopic.entries.firstOrNull { it.name == prefs.getString(KEY_TOPIC, null) }
            ?: return null
        val phase = PhoneGatePhase.entries.firstOrNull { it.name == prefs.getString(KEY_PHASE, null) }
            ?: PhoneGatePhase.ACTIVE
        val reason = prefs.getString(KEY_REASON, null)?.trim()?.takeIf { it.isNotEmpty() } ?: topic.label
        return PhoneGateSession(
            id = prefs.getLong(KEY_ID, startedAt).takeIf { it > 0L } ?: startedAt,
            topic = topic,
            reason = reason,
            startedAt = startedAt,
            endsAt = endsAt,
            phase = phase,
            extraMinutes = prefs.getInt(KEY_EXTRA_MINUTES, 0).coerceAtLeast(0),
        )
    }

    fun start(topic: PhoneGateTopic, reason: String, now: Long): PhoneGateSession {
        val session = PhoneGateRules.start(topic, reason, now)
        save(session)
        return session
    }

    fun save(session: PhoneGateSession) {
        prefs.edit()
            .putLong(KEY_ID, session.id)
            .putString(KEY_TOPIC, session.topic.name)
            .putString(KEY_REASON, session.reason)
            .putLong(KEY_STARTED_AT, session.startedAt)
            .putLong(KEY_ENDS_AT, session.endsAt)
            .putString(KEY_PHASE, session.phase.name)
            .putInt(KEY_EXTRA_MINUTES, session.extraMinutes)
            .apply()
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

    companion object {
        const val PREFS_NAME = "irl_phone_gate"
        private const val KEY_ID = "id"
        private const val KEY_TOPIC = "topic"
        private const val KEY_REASON = "reason"
        private const val KEY_STARTED_AT = "started_at"
        private const val KEY_ENDS_AT = "ends_at"
        private const val KEY_PHASE = "phase"
        private const val KEY_EXTRA_MINUTES = "extra_minutes"
    }
}
