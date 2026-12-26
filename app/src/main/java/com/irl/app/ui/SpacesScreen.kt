package com.irl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.irl.app.data.AnchorTriggerKind
import com.irl.app.data.IrlSpace

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpacesScreen(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    onSettings: () -> Unit = {},
) {
    val settings = state.settings
    val colors = irlColors
    var scanningQr by rememberSaveable { mutableStateOf(false) }
    var creatingAnchor by rememberSaveable { mutableStateOf(false) }
    var selectedAnchorId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingAnchorId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRhythmHour by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingPrimaryGoal by rememberSaveable { mutableStateOf(false) }
    var handledScanRequest by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(state.scanQrRequest) {
        if (state.scanQrRequest > handledScanRequest) {
            handledScanRequest = state.scanQrRequest
            scanningQr = true
        }
    }

    val rhythmSummary = remember(state.hourlyRhythm) {
        val bouts = state.hourlyRhythm.sumOf { it.scrollBoutCount }
        val pickups = state.hourlyRhythm.sumOf { it.emptyPickupCount }
        val hops = state.hourlyRhythm.sumOf { it.hopCount }
        val peakHour = state.hourlyRhythm.maxByOrNull { it.activeMillis }?.takeIf { it.activeMillis > 0 }?.hour
        RhythmSummary(
            scrollBouts = bouts,
            emptyPickups = pickups,
            socialHops = hops,
            peakHour = peakHour,
        )
    }

    Screen(header = {
        HeaderBar {
            HeaderTitle("Spaces")
            Spacer(Modifier.weight(1f))
            HeaderAction(IrlIcon.Plus, "Create anchor") { creatingAnchor = true }
            HeaderAction(IrlIcon.Settings, "Settings", onSettings)
        }
    }) {
        item(key = "rhythm_summary", contentType = "card") {
            GlassCard {
                SectionLabel("Today's Rhythm")
                if (!state.permissions.usageGranted &&
                    rhythmSummary.scrollBouts == 0 &&
                    rhythmSummary.emptyPickups == 0 &&
                    rhythmSummary.socialHops == 0
                ) {
                    Text(
                        "Enable usage access to see scroll bouts, quick pickups, and social hops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                    )
                    IrlButton("Enable usage access", { onAction(IrlAction.OpenUsageAccess) })
                } else {
                    Text(
                        "${rhythmSummary.scrollBouts} scroll bouts (5 min or longer), " +
                            "${rhythmSummary.emptyPickups} empty pickups, ${rhythmSummary.socialHops} social hops.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    HourlyRhythmStrip(
                        rows = state.hourlyRhythm,
                        selectedHour = selectedRhythmHour,
                        colors = colors,
                        onSelectHour = { selectedRhythmHour = it },
                    )
                    val peakText = rhythmSummary.peakHour?.let { hour ->
                        "Peak active hour so far: ${formatHourRange(hour)}."
                    } ?: "Quiet day recorded so far."
                    Text(peakText, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                }
            }
        }

        item(key = "active_space_card", contentType = "card") {
            GlassCard {
                SectionLabel("Active Space")
                Text(settings.activeSpace.label, style = MaterialTheme.typography.titleLarge)
                Text(
                    spaceGuidance(settings.activeSpace),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
                Presets(IrlSpace.entries, settings.activeSpace, label = { it.label }) { space ->
                    onAction(IrlAction.SetSpace(space))
                }
                if (settings.activeSpace != IrlSpace.DEFAULT) {
                    IrlButton("Return to Default", { onAction(IrlAction.SetSpace(IrlSpace.DEFAULT)) })
                }
                SettingsDivider()
                SettingLink(
                    "What you are working for",
                    settings.primaryGoal.ifBlank { "Set your main focus (e.g. Exam, Project)" },
                    IrlIcon.Reward,
                ) { editingPrimaryGoal = true }
            }
        }

        item(key = "anchors_header", contentType = "card") {
            GlassCard {
                SectionLabel("Physical Anchors")
                Text(
                    "Pair a desk QR card or NFC sticker with a Space and optional timer. Tap Activate on any saved anchor to test it immediately without printing first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IrlButton("Scan QR", { scanningQr = true }, filled = true)
                    IrlButton("Create anchor", { creatingAnchor = true }, icon = IrlIcon.Plus)
                    if (state.anchors.isEmpty()) {
                        IrlButton(
                            "Add sample anchor",
                            {
                                onAction(
                                    IrlAction.SaveAnchor(
                                        label = "Desk Focus",
                                        triggerKind = AnchorTriggerKind.QR_IRL,
                                        space = IrlSpace.DEEP_FOCUS,
                                        taskTitle = "Deep work",
                                        durationMinutes = 25,
                                    ),
                                )
                            },
                        )
                    }
                }
                if (state.anchors.isEmpty()) {
                    Text(
                        "No physical anchors saved yet. Add a sample anchor to test Space + timer toggling right away, or create a printable QR card / NFC sticker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }
        }

        if (state.anchors.isNotEmpty()) {
            items(
                items = state.anchors,
                key = { it.id },
                contentType = { "anchor" },
            ) { anchor ->
                val isActive = settings.activeSpaceAnchorId == anchor.id
                AnchorRowCard(
                    anchor = anchor,
                    active = isActive,
                    colors = colors,
                    onOpenCard = { selectedAnchorId = anchor.id },
                    onToggle = { onAction(IrlAction.TriggerAnchor(anchor.id)) },
                    onDelete = { deletingAnchorId = anchor.id },
                )
            }
        }
    }

    if (scanningQr) {
        QrScannerDialog(
            onAnchorDecoded = { anchorId ->
                scanningQr = false
                onAction(IrlAction.TriggerAnchor(anchorId))
            },
            onDismiss = { scanningQr = false },
            onCreateManual = {
                scanningQr = false
                creatingAnchor = true
            },
        )
    }

    if (creatingAnchor) {
        CreateAnchorDialog(
            onDismiss = { creatingAnchor = false },
            onSave = { label, kind, space, taskTitle, minutes ->
                onAction(
                    IrlAction.SaveAnchor(
                        label = label,
                        triggerKind = kind,
                        space = space,
                        taskTitle = taskTitle,
                        durationMinutes = minutes,
                    ),
                )
            },
        )
    }

    val selectedAnchor = selectedAnchorId?.let { id -> state.anchors.firstOrNull { it.id == id } }
    if (selectedAnchor != null) {
        AnchorCardDialog(
            anchor = selectedAnchor,
            onTrigger = { onAction(IrlAction.TriggerAnchor(it)) },
            onDismiss = { selectedAnchorId = null },
        )
    }

    if (editingPrimaryGoal) {
        PrimaryGoalDialog(
            initial = settings.primaryGoal,
            onDismiss = { editingPrimaryGoal = false },
            onSave = {
                onAction(IrlAction.SetPrimaryGoal(it))
                editingPrimaryGoal = false
            },
        )
    }

    val deletingAnchor = deletingAnchorId?.let { id -> state.anchors.firstOrNull { it.id == id } }
    if (deletingAnchor != null) {
        ConfirmationDialog(
            title = "Delete ${deletingAnchor.label}?",
            description = "Any printed QR cards or NFC stickers paired with this anchor will stop triggering it.",
            confirm = "Delete",
            onDismiss = { deletingAnchorId = null },
            onAccept = {
                onAction(IrlAction.DeleteAnchor(deletingAnchor.id))
                deletingAnchorId = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnchorRowCard(
    anchor: UiAnchor,
    active: Boolean,
    colors: IrlColors,
    onOpenCard: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(anchor.label, style = MaterialTheme.typography.titleMedium)
                val kindLabel = if (anchor.triggerKind == AnchorTriggerKind.QR_IRL) "QR card" else "NFC sticker"
                val taskPart = if (anchor.taskTitle.isNotBlank()) {
                    ", ${anchor.taskTitle} (${anchor.durationMinutes} min)"
                } else {
                    ""
                }
                Text(
                    "${anchor.space.label}, $kindLabel$taskPart",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            if (active) {
                Text(
                    "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.mutedFill)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        if (anchor.triggerCount > 0) {
            val countText = if (anchor.triggerCount == 1) "Used 1 time" else "Used ${anchor.triggerCount} times"
            Text(countText, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IrlButton(
                if (active) "End" else "Activate",
                onToggle,
                filled = true,
            )
            IrlButton("QR & NFC", onOpenCard, icon = IrlIcon.Share)
            IrlButton("Delete", onDelete)
        }
    }
}

private data class RhythmSummary(
    val scrollBouts: Int,
    val emptyPickups: Int,
    val socialHops: Int,
    val peakHour: Int?,
)

private fun spaceGuidance(space: IrlSpace): String = when (space) {
    IrlSpace.DEFAULT -> "Normal 5-minute screen-time reminders and full Home cards."
    IrlSpace.DEEP_FOCUS -> "Quiets routine screen-time pop-ups and hides Home distraction cards while you work."
    IrlSpace.STUDY -> "Sets a 25-minute focus pace and pairs reminders with your Learning check-in."
    IrlSpace.WIND_DOWN -> "Softens evening check-ins and aligns with your bedtime window."
}
