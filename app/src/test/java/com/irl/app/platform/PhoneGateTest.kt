package com.irl.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneGateTest {
    @Test
    fun topicsUseDistinctTopicSpecificTimers() {
        assertEquals(5, PhoneGateTopic.CALLING.minutes)
        assertEquals(3, PhoneGateTopic.MESSAGES.minutes)
        assertEquals(10, PhoneGateTopic.URGENT.minutes)
        assertEquals(2, PhoneGateTopic.ENTERTAINMENT.minutes)
        assertEquals(5, PhoneGateTopic.CUSTOM.minutes)
        assertEquals(5, PhoneGateRules.EXTRA_MINUTES)
        assertEquals(5, PhoneGateTopic.entries.size)
    }

    @Test
    fun startSetsTopicTimerAndFallsBackToTopicLabelForBlankReason() {
        val start = 1_000_000L
        val calling = PhoneGateRules.start(PhoneGateTopic.CALLING, "  Call mum  ", start)
        assertEquals(PhoneGatePhase.ACTIVE, calling.phase)
        assertEquals("Call mum", calling.reason)
        assertEquals(start, calling.startedAt)
        assertEquals(start + 5 * MILLIS_PER_MINUTE, calling.endsAt)
        assertEquals(0, calling.extraMinutes)

        val blank = PhoneGateRules.start(PhoneGateTopic.ENTERTAINMENT, "   ", start)
        assertEquals("Entertainment", blank.reason)
        assertEquals(start + 2 * MILLIS_PER_MINUTE, blank.endsAt)

        val long = PhoneGateRules.start(PhoneGateTopic.CUSTOM, "x".repeat(300), start)
        assertEquals(120, long.reason.length)
    }

    @Test
    fun tickMovesActiveTimerToCheckInOnlyAtZero() {
        val session = PhoneGateRules.start(PhoneGateTopic.MESSAGES, "Reply to Sam", 10_000L)
        val endsAt = session.endsAt
        assertEquals(session, PhoneGateRules.tick(session, endsAt - 1))
        val asking = PhoneGateRules.tick(session, endsAt)
        assertEquals(PhoneGatePhase.ASKING, asking.phase)
        assertEquals(asking, PhoneGateRules.tick(asking, endsAt + 60_000))
    }

    @Test
    fun noGrantsExtraFiveMinutesAndYesFinishesTask() {
        val session = PhoneGateRules.start(PhoneGateTopic.URGENT, "Pay bill", 0L)
        val asking = PhoneGateRules.tick(session, session.endsAt)

        // Answers are ignored unless the check-in question is showing.
        assertEquals(session, PhoneGateRules.answer(session, done = true, now = session.endsAt))

        val answeredNo = PhoneGateRules.answer(asking, done = false, now = session.endsAt)
        assertEquals(PhoneGatePhase.ACTIVE, answeredNo.phase)
        assertEquals(session.endsAt + PhoneGateRules.EXTRA_MILLIS, answeredNo.endsAt)
        assertEquals(5, answeredNo.extraMinutes)

        val askingAgain = PhoneGateRules.tick(answeredNo, answeredNo.endsAt)
        assertEquals(PhoneGatePhase.ASKING, askingAgain.phase)
        val answeredNoAgain = PhoneGateRules.answer(askingAgain, done = false, now = answeredNo.endsAt)
        assertEquals(10, answeredNoAgain.extraMinutes)
        assertEquals(answeredNo.endsAt + PhoneGateRules.EXTRA_MILLIS, answeredNoAgain.endsAt)

        val done = PhoneGateRules.answer(askingAgain, done = true, now = answeredNo.endsAt)
        assertEquals(PhoneGatePhase.DONE, done.phase)
        // Done keeps its last timer values; only the UI actions change.
        assertEquals(askingAgain.endsAt, done.endsAt)
    }

    @Test
    fun remainingTimeOnlyCountsWhileActiveAndFormatsCountdown() {
        val session = PhoneGateRules.start(PhoneGateTopic.ENTERTAINMENT, "Scroll", 100_000L)
        assertEquals(120_000L, PhoneGateRules.remainingMillis(session, 100_000L))
        assertEquals(0L, PhoneGateRules.remainingMillis(session, session.endsAt + 1))
        val asking = PhoneGateRules.tick(session, session.endsAt)
        assertFalse(PhoneGateRules.remainingMillis(asking, session.endsAt - 5_000L) > 0)
        val done = PhoneGateRules.answer(asking, true, session.endsAt)
        assertEquals(0L, PhoneGateRules.remainingMillis(done, session.endsAt))

        assertEquals("0:00", PhoneGateRules.formatRemaining(0L))
        assertEquals("0:01", PhoneGateRules.formatRemaining(1L))
        assertEquals("1:01", PhoneGateRules.formatRemaining(61_000L))
        assertEquals("5:00", PhoneGateRules.formatRemaining(5 * MILLIS_PER_MINUTE))
        assertTrue(PhoneGateRules.formatRemaining(-50L) == "0:00")
    }
}
