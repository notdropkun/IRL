package com.irl.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.irl.app.platform.AwarenessDiagnostics
import com.irl.app.platform.formatAwarenessTime
import com.irl.app.ui.IrlButton
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
internal fun CreatorAwarenessDiagnostics(app: IrlApplication) {
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<AwarenessDiagnostics?>(null) }
    var testMilestone by rememberSaveable { mutableLongStateOf(-1L) }
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(app) { snapshot = app.platform.awarenessDiagnostics() }
    Text("Awareness diagnostics", style = MaterialTheme.typography.titleMedium)
    snapshot?.let {
        val background = when {
            !it.monitoring -> "paused"
            !it.usageAccess -> "waiting for Usage Access"
            !it.interactive -> "waiting for unlock"
            it.sampleDueInMillis != null -> "next sample eligible in ${it.sampleDueInMillis / 1000}s"
            else -> "periodic reconciliation available"
        }
        Text(
            listOf(
                "Monitoring ${if (it.monitoring) "active" else "inactive"}",
                "Recorded active time ${formatAwarenessTime(it.recordedMillis)}",
                "Last reconciliation ${timestamp(it.lastReconciledAt)}",
                "Overall posted ${timestamp(it.overallPublishedAt)} · dismissed ${timestamp(it.overallDismissedAt)}",
                "App card posted ${timestamp(it.appPublishedAt)} · dismissed ${timestamp(it.appDismissedAt)}",
                "Cards present · overall ${yesNo(it.overallPresent)} · app ${yesNo(it.appPresent)}",
                "Last posted milestone ${it.lastPublishedMilestone?.let { bucket -> "${bucket * 5} min" } ?: "none"}",
                "Next active milestone ${it.nextMilestone * 5} min",
                "Background $background",
                "Usage Access ${allowed(it.usageAccess)} · notifications ${allowed(it.notificationsAllowed)}",
                "Overall channel ${allowed(it.overallChannelEnabled)} · IRL toggle ${allowed(it.overallAllowed)}",
                "App channel ${allowed(it.appChannelEnabled)} · IRL toggle ${allowed(it.appAllowed)}",
                "Battery restricted ${yesNo(it.batteryRestricted)}",
                "Last error ${it.lastError ?: "none this session"}",
            ).joinToString("\n"),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    IrlButton("Refresh diagnostics", { scope.launch { snapshot = app.platform.awarenessDiagnostics() } })
    IrlButton(if (testMilestone < 0) "Post milestone test" else "Advance simulated 5 minutes", {
        if (CreatorPreviews.milestone(app, testMilestone + 1, testMilestone)) {
            testMilestone++
            result = "Sample posted. Swipe it away and advance again."
        } else {
            result = "Could not post. Check Android’s Creator preview notification channel."
        }
    })
    result?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

private fun timestamp(value: Long?) = value?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "unavailable"
private fun yesNo(value: Boolean) = if (value) "yes" else "no"
private fun allowed(value: Boolean) = if (value) "enabled" else "disabled"
