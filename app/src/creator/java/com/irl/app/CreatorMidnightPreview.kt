package com.irl.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.irl.app.platform.Signal
import com.irl.app.platform.UsageSignal
import com.irl.app.platform.UsageTimeline
import com.irl.app.platform.awarenessMilestone
import com.irl.app.platform.formatAwarenessTime
import com.irl.app.ui.IrlButton
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun CreatorMidnightPreview() {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val zone = ZoneId.systemDefault()
    val day = LocalDate.now(zone)
    val midnight = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val previousMidnight = day.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val session = midnight - 11 * 60_000L
    val signals = listOf(UsageSignal(session, Signal.DISPLAY_ON), UsageSignal(session, Signal.UNLOCKED),
        UsageSignal(session, Signal.APP_RESUMED, "preview.reader"))
    val minutes = listOf(-1, 0, 5)[step]
    val now = midnight + minutes * 60_000L
    val start = if (minutes < 0) previousMidnight else midnight
    val total = UsageTimeline.measure(signals, start, now, emptySet()).totalMillis
    val time = listOf("11:59 PM", "12:00 AM", "12:05 AM")[step]
    Text("Midnight preview · $time")
    Text("Simulated session · ${formatAwarenessTime(total)} today · milestone ${awarenessMilestone(total) * 5} min")
    IrlButton(listOf("Cross midnight", "Advance five minutes", "Replay midnight")[step], {
        step = (step + 1) % 3
    })
}
