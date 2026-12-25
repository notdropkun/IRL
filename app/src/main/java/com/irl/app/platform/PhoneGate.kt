package com.irl.app.platform

import java.util.Locale

enum class PhoneGateTopic(
    val label: String,
    val code: String,
    val minutes: Int,
    val hint: String,
    val accentArgb: Long,
) {
    CALLING("Calling", "CAL", 5, "A call or voice chat", 0xFF34C759),
    MESSAGES("Messages", "MSG", 3, "Replying to someone", 0xFF0A84FF),
    URGENT("Urgent", "URG", 10, "Something time-sensitive", 0xFFFF453A),
    ENTERTAINMENT("Entertainment", "ENT", 2, "A quick scroll, video or game", 0xFFBF5AF2),
    CUSTOM("Something else", "CST", 5, "Tell IRL why you opened your phone", 0xFFFFD60A),
}

enum class PhoneGatePhase { ACTIVE, ASKING, DONE }

data class PhoneGateSession(
    val id: Long,
    val topic: PhoneGateTopic,
    val reason: String,
    val startedAt: Long,
    val endsAt: Long,
    val phase: PhoneGatePhase = PhoneGatePhase.ACTIVE,
    val extraMinutes: Int = 0,
)

internal object PhoneGateRules {
    const val EXTRA_MINUTES = 5
    const val EXTRA_MILLIS = EXTRA_MINUTES * MILLIS_PER_MINUTE

    fun start(topic: PhoneGateTopic, reason: String, now: Long): PhoneGateSession {
        val trimmed = reason.trim().take(120)
        return PhoneGateSession(
            id = now,
            topic = topic,
            reason = trimmed.ifBlank { topic.label },
            startedAt = now,
            endsAt = now + topic.minutes * MILLIS_PER_MINUTE,
            phase = PhoneGatePhase.ACTIVE,
            extraMinutes = 0,
        )
    }

    /** Moves an active timer to the check-in question once its countdown reaches zero. */
    fun tick(session: PhoneGateSession, now: Long): PhoneGateSession =
        if (session.phase == PhoneGatePhase.ACTIVE && now >= session.endsAt) {
            session.copy(phase = PhoneGatePhase.ASKING)
        } else {
            session
        }

    /** Yes marks the task done; No grants one extra five-minute window. */
    fun answer(session: PhoneGateSession, done: Boolean, now: Long): PhoneGateSession {
        if (session.phase != PhoneGatePhase.ASKING) return session
        return if (done) {
            session.copy(phase = PhoneGatePhase.DONE)
        } else {
            session.copy(
                phase = PhoneGatePhase.ACTIVE,
                endsAt = now + EXTRA_MILLIS,
                extraMinutes = session.extraMinutes + EXTRA_MINUTES,
            )
        }
    }

    fun remainingMillis(session: PhoneGateSession, now: Long): Long =
        if (session.phase == PhoneGatePhase.ACTIVE) {
            (session.endsAt - now).coerceAtLeast(0L)
        } else {
            0L
        }

    fun formatRemaining(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1_000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
