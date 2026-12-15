package com.irl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.irl.app.R

@Composable
internal fun IrlDialog(
    title: String,
    description: String?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sounds = LocalIrlSounds.current
    LaunchedEffect(Unit) { sounds?.play(IrlSoundCue.SHEET_OPEN) }
    Dialog(onDismissRequest = onDismiss) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val style = if (LocalIrlMotion.current) R.style.IrlDialogMotion else R.style.IrlDialogReducedMotion
        SideEffect {
            if (window != null && window.attributes.windowAnimations != style) window.setWindowAnimations(style)
        }
        val surface = MaterialTheme.colorScheme.surfaceContainerHigh
        Column(
            Modifier.fillMaxWidth().imePadding().glassSurface(irlColors, fill = Brush.verticalGradient(
                listOf(surface, surface),
            ))
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = irlColors.primaryText)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DialogActions(label: String, onDismiss: () -> Unit, enabled: Boolean = true, onAccept: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IrlButton("Close", onDismiss)
        IrlButton(label, onAccept, filled = true, enabled = enabled)
    }
}

@Composable
internal fun ConfirmationDialog(title: String, description: String, confirm: String, onDismiss: () -> Unit, onAccept: () -> Unit) {
    IrlDialog(title, description, onDismiss) {
        DialogActions(confirm, onDismiss, onAccept = onAccept)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> Presets(values: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        values.forEach { value ->
            val active = selected == value
            Column(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(21.dp))
                    .background(if (active) irlColors.action else irlColors.mutedFill)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(value) })
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    label(value),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) irlColors.onAction else irlColors.accentText,
                )
            }
        }
    }
}

@Composable
internal fun IntervalEditor(type: UiInterval, current: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val (heading, choices, range) = when (type) {
        UiInterval.Goal -> Triple("Daily screen-time goal", listOf(120, 180, 240), 1..1440)
        UiInterval.FollowUp -> Triple("Task follow-up delay", listOf(5, 10, 15, 20, 30), 5..1440)
    }
    var input by rememberSaveable(type) { mutableStateOf(current.toString()) }
    val selected = input.toIntOrNull()
    val validInput = selected != null && selected in range
    val hint = if (type == UiInterval.Goal) mascotCaption("settings_goal", "Set your own daily screen-time goal.") else null
    IrlDialog(heading, hint, onDismiss) {
        Presets(choices, selected ?: -1, label = { formatUsage(it * 60_000L) }) {
            input = it.toString()
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter(Char::isDigit).take(4) },
            label = { Text("Minutes") },
            supportingText = {
                Text("${range.first} to ${range.last} minutes")
            },
            isError = input.isNotEmpty() && !validInput,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogActions("Save", onDismiss, validInput) {
            if (selected != null) onSave(selected)
        }
    }
}
