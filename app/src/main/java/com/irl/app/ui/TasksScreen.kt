package com.irl.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.math.max

internal val ongoingStatuses = setOf(UiTaskStatus.Draft, UiTaskStatus.Active, UiTaskStatus.Elapsed, UiTaskStatus.Paused)

@Composable
internal fun TasksScreen(
    tasks: List<UiTask>,
    onAction: (IrlAction) -> Unit,
    newTaskRequest: Int = 0,
    onSettings: () -> Unit = {},
) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var handledNewTaskRequest by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(newTaskRequest) {
        if (newTaskRequest > handledNewTaskRequest) {
            handledNewTaskRequest = newTaskRequest
            editorOpen = true
        }
    }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var extendingId by rememberSaveable { mutableStateOf<String?>(null) }
    var cancellingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val ongoing = tasks.filter { it.status in ongoingStatuses }
    val history = tasks.filter { it.status !in ongoingStatuses }
    val motion = LocalIrlMotion.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var previousOngoing by remember { mutableStateOf(ongoing) }
    var completion by remember { mutableStateOf<UiTask?>(null) }
    var sparkTrigger by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { previousOngoing = ongoing }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { completion = null }
    LaunchedEffect(tasks) {
        val ongoingIds = previousOngoing.mapTo(HashSet(), UiTask::id)
        previousOngoing = ongoing
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            history.firstOrNull { it.status == UiTaskStatus.Completed && it.id in ongoingIds }?.let {
                completion = it
                sparkTrigger++
            }
        }
    }
    LaunchedEffect(completion?.id) {
        if (completion != null) {
            delay(3200L)
            completion = null
        }
    }

    Screen(header = {
        HeaderBar {
            HeaderTitle("Tasks")
            Spacer(Modifier.weight(1f))
            HeaderAction(IrlIcon.Plus, "New task") {
                editingId = null
                editorOpen = true
            }
            HeaderAction(IrlIcon.Settings, "Settings", onSettings)
        }
    }) {
        item {
            Column {
                AnimatedContent(
                    targetState = completion,
                    contentKey = { it?.id },
                    transitionSpec = {
                        if (motion) {
                            (fadeIn(tween(170)) togetherWith fadeOut(tween(120))) using
                                SizeTransform { _, _ -> tween(190) }
                        } else (EnterTransition.None togetherWith ExitTransition.None) using null
                    },
                    label = "Confirmed task completion",
                ) { task ->
                    if (task != null) {
                        Row(
                            Modifier.padding(top = 10.dp).fillMaxWidth().glassSurface(irlColors).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(34.dp).background(irlColors.mutedFill, CircleShape), contentAlignment = Alignment.Center) {
                                    IrlGlyph(IrlIcon.Check, irlColors.accentText, Modifier.size(18.dp))
                                }
                                ClickSparkBurst(sparkTrigger, irlColors.accentText, Modifier.size(38.dp))
                            }
                            Column {
                                Text("Task complete", style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
                                Text(task.title, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        item { SectionLabel("In progress") }
        if (ongoing.isEmpty()) {
            item {
                GlassCard {
                    Text("Nothing in progress", style = MaterialTheme.typography.titleMedium)
                    Text("Add a task here or from a screen-time reminder.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                    IrlButton("Add task", { editorOpen = true }, filled = true, icon = IrlIcon.Plus)
                }
            }
        }
        items(ongoing, key = { it.id }, contentType = { "ongoing_task" }) { task ->
            GlassCard(if (LocalIrlMotion.current) Modifier.animateItem() else Modifier) {
                Text(task.title, style = MaterialTheme.typography.titleLarge)
                TaskTiming(task) { status ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (status == UiTaskStatus.Draft) {
                            IrlButton("Choose duration", { editingId = task.id; editorOpen = true }, filled = true, icon = IrlIcon.Time)
                        } else {
                            IrlButton("Mark done", {
                                sparkTrigger++
                                onAction(IrlAction.CompleteTask(task.id))
                            }, filled = true, icon = IrlIcon.Check)
                            if (status == UiTaskStatus.Active) IrlButton("Pause", { onAction(IrlAction.PauseTask(task.id)) })
                            if (status == UiTaskStatus.Paused) IrlButton("Resume", { onAction(IrlAction.ResumeTask(task.id)) })
                            IrlButton("Extend", { extendingId = task.id })
                            IrlButton("Edit", { editingId = task.id; editorOpen = true })
                        }
                        IrlButton("Cancel task", { cancellingId = task.id })
                    }
                }
            }
        }
        item { SectionLabel("History") }
        if (history.isEmpty()) {
            item {
                GlassCard {
                    Text("Finished and cancelled tasks will appear here.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                }
            }
        }
        items(history, key = { it.id }, contentType = { "history_task" }) { task ->
            GlassCard(if (LocalIrlMotion.current) Modifier.animateItem() else Modifier) {
                val completed = task.status == UiTaskStatus.Completed
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Box(Modifier.size(34.dp).background(irlColors.mutedFill, CircleShape), contentAlignment = Alignment.Center) {
                        IrlGlyph(if (completed) IrlIcon.Check else IrlIcon.Time, irlColors.accentText, Modifier.size(17.dp))
                    }
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                }
                Text(if (completed) "Completed" else "Cancelled", style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
                IrlButton("Delete", { deletingId = task.id })
            }
        }
    }
    if (editorOpen) {
        val task = tasks.firstOrNull { it.id == editingId }
        TaskEditor(task, onDismiss = { editorOpen = false; editingId = null }) { title, minutes ->
            when {
                task == null -> onAction(IrlAction.CreateTask(title, minutes))
                task.status == UiTaskStatus.Draft -> onAction(IrlAction.StartDraft(task.id, minutes))
                else -> onAction(IrlAction.EditTask(task.id, title, minutes))
            }
            editorOpen = false
            editingId = null
        }
    }
    extendingId?.let { id ->
        var selection by rememberSaveable(id) { mutableIntStateOf(5) }
        IrlDialog("Add more time", "Choose how much time to add.", onDismiss = { extendingId = null }) {
            Presets(taskPresets, selection, { "$it min" }) { selection = it }
            DialogActions("Extend task", onDismiss = { extendingId = null }) {
                onAction(IrlAction.ExtendTask(id, selection))
                extendingId = null
            }
        }
    }
    cancellingId?.let { id ->
        ConfirmationDialog("Cancel this task?", "Its timer and reminders will stop.", "Cancel task", { cancellingId = null }) {
            onAction(IrlAction.CancelTask(id))
            cancellingId = null
        }
    }
    deletingId?.let { id ->
        ConfirmationDialog("Delete this task?", "The task will be removed from your history.", "Delete task", { deletingId = null }) {
            onAction(IrlAction.DeleteTask(id))
            deletingId = null
        }
    }
}

@Composable
internal fun TaskTiming(task: UiTask, controls: (@Composable (UiTaskStatus) -> Unit)? = null) {
    val due = task.dueAtMillis
    var now by remember(task.id, due) { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (due != null && task.status == UiTaskStatus.Active) {
        LaunchedEffect(due, lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                now = System.currentTimeMillis()
                while (now < due) {
                    delay(minOf(1000L, due - now))
                    now = System.currentTimeMillis()
                }
            }
        }
    }
    val status = if (task.status == UiTaskStatus.Active && due != null && due <= now) UiTaskStatus.Elapsed else task.status
    val timing = when {
        status == UiTaskStatus.Draft -> "Choose a duration to start."
        status == UiTaskStatus.Paused -> "Paused · ${((task.pausedRemainingMillis ?: 0L) + 59_999) / 60_000} min remaining"
        status == UiTaskStatus.Elapsed -> "Time's up"
        due == null -> "${task.durationMinutes} min"
        else -> {
            val seconds = max(0, (due - now + 999) / 1000)
            if (seconds >= 60) "${(seconds + 59) / 60} min remaining" else "$seconds sec remaining"
        }
    }
    val motion = LocalIrlMotion.current
    AnimatedContent(
        targetState = status to timing,
        contentKey = { it.first },
        transitionSpec = {
            if (motion) fadeIn() togetherWith fadeOut()
            else (EnterTransition.None togetherWith ExitTransition.None) using null
        },
        contentAlignment = Alignment.CenterStart,
        label = "Task timer status",
    ) { (_, label) -> Text(label, style = MaterialTheme.typography.labelLarge, color = irlColors.accentText) }
    controls?.invoke(status)
}

private val taskPresets = listOf(5, 15, 30)

@Composable
internal fun TaskEditor(
    task: UiTask? = null,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    val draft = task?.status == UiTaskStatus.Draft
    var title by rememberSaveable(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var inputMinutes by rememberSaveable(task?.id) {
        mutableStateOf((task?.durationMinutes?.takeIf { it > 0 } ?: 15).toString())
    }
    val minutes = inputMinutes.toIntOrNull()
    val validMinutes = minutes != null && (if (draft) minutes in taskPresets else minutes in 1..1440)
    val heading = when {
        draft -> "Start this task"
        task != null -> "Edit task"
        else -> "New task"
    }
    IrlDialog(heading, null, onDismiss) {
        OutlinedTextField(
            value = title,
            onValueChange = { input ->
                val count = input.codePointCount(0, input.length).coerceAtMost(120)
                title = input.substring(0, input.offsetByCodePoints(0, count))
            },
            label = { Text("Task name") },
            singleLine = true,
            readOnly = draft,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().testTag("task-title"),
        )
        Text("Duration", style = MaterialTheme.typography.labelLarge)
        Presets(taskPresets, minutes ?: -1, { "$it min" }) { inputMinutes = it.toString() }
        if (!draft) {
            OutlinedTextField(
                value = inputMinutes,
                onValueChange = { inputMinutes = it.filter { c -> c in '0'..'9' }.take(4) },
                label = { Text("Minutes") },
                singleLine = true,
                isError = inputMinutes.isNotEmpty() && !validMinutes,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DialogActions(if (task == null || draft) "Start task" else "Save changes", onDismiss, title.isNotBlank() && validMinutes) {
            if (minutes != null) onSave(title.trim(), minutes)
        }
    }
}
