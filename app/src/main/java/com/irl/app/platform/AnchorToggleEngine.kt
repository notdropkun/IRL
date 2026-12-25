package com.irl.app.platform

import com.irl.app.data.IrlDao
import com.irl.app.data.IrlRepository
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.Task
import com.irl.app.data.TaskRules
import com.irl.app.data.TaskStatus
import com.irl.app.data.WorldAnchor
import java.util.Locale
import java.util.UUID

internal object AnchorUriParser {
    private val uuidRegex = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    private const val PREFIX = "irl://anchor/"

    fun parseUri(raw: String?): String? {
        if (raw == null) return null
        val trimmed = raw.trim()
        if (trimmed != raw || !trimmed.startsWith(PREFIX)) return null
        val candidate = trimmed.removePrefix(PREFIX)
        if (!uuidRegex.matches(candidate)) return null
        return candidate.lowercase(Locale.ROOT)
    }

    fun formatUri(anchorId: String): String? {
        val clean = anchorId.trim()
        if (!uuidRegex.matches(clean)) return null
        return "$PREFIX${clean.lowercase(Locale.ROOT)}"
    }
}

internal data class AnchorUndoToken(
    val id: String,
    val anchorId: String,
    val anchorLabel: String,
    val previousSpaceId: String,
    val completedTaskId: String?,
    val previousTaskStatus: TaskStatus?,
    val previousTaskDueAt: Long?,
    val previousTaskPausedRemainingMillis: Long?,
    val expiresAtMillis: Long,
)

internal sealed interface AnchorTriggerOutcome {
    data object UnknownAnchor : AnchorTriggerOutcome
    data class Debounced(val anchor: WorldAnchor) : AnchorTriggerOutcome
    data class Activated(val anchor: WorldAnchor, val space: IrlSpace, val startedTask: Task?) : AnchorTriggerOutcome
    data class ToggledOff(
        val anchor: WorldAnchor,
        val completedTask: Task?,
        val undoToken: AnchorUndoToken,
    ) : AnchorTriggerOutcome
}

internal interface AnchorTransitionScope {
    val now: Long
    val settings: IrlSettings
    suspend fun anchor(id: String): WorldAnchor?
    suspend fun upsertAnchor(anchor: WorldAnchor)
    suspend fun task(id: String): Task?
    suspend fun insertTask(task: Task)
    suspend fun updateTask(task: Task)
    suspend fun updateSettings(transform: (IrlSettings) -> IrlSettings): IrlSettings
}

internal interface AnchorStore {
    suspend fun <T> inTransaction(block: suspend AnchorTransitionScope.() -> T): T
}

internal class RepositoryAnchorStore(private val repository: IrlRepository) : AnchorStore {
    override suspend fun <T> inTransaction(block: suspend AnchorTransitionScope.() -> T): T =
        repository.withAnchorTransition { initialSettings, update, dao: IrlDao, timestamp ->
            val scope = object : AnchorTransitionScope {
                override val now: Long = timestamp
                override var settings: IrlSettings = initialSettings
                    private set

                override suspend fun anchor(id: String): WorldAnchor? = dao.anchor(id)
                override suspend fun upsertAnchor(anchor: WorldAnchor) = dao.upsertAnchor(anchor)
                override suspend fun task(id: String): Task? = dao.task(id)
                override suspend fun insertTask(task: Task) = dao.insertTask(task)
                override suspend fun updateTask(task: Task) = dao.updateTask(task)
                override suspend fun updateSettings(transform: (IrlSettings) -> IrlSettings): IrlSettings {
                    val updated = update(transform)
                    settings = updated
                    return updated
                }
            }
            scope.block()
        }
}

internal class AnchorToggleEngine(private val store: AnchorStore) {
    constructor(repository: IrlRepository) : this(RepositoryAnchorStore(repository))

    suspend fun trigger(anchorId: String): AnchorTriggerOutcome {
        val normalizedId = anchorId.trim().lowercase(Locale.ROOT)
        return store.inTransaction {
            val anchor = anchor(normalizedId) ?: return@inTransaction AnchorTriggerOutcome.UnknownAnchor
            if (anchor.lastTriggeredAt > 0L && now - anchor.lastTriggeredAt < ANCHOR_DEBOUNCE_MILLIS) {
                return@inTransaction AnchorTriggerOutcome.Debounced(anchor)
            }

            val updatedAnchor = anchor.copy(
                lastTriggeredAt = now,
                triggerCount = anchor.triggerCount + 1,
            )
            val linkedTask = settings.activeAnchorTaskId?.let { task(it) }
            val linkedTaskRunning = linkedTask != null && linkedTask.status in setOf(
                TaskStatus.ACTIVE,
                TaskStatus.ELAPSED,
                TaskStatus.PAUSED,
            )
            val isSameActiveAnchor = anchor.id == settings.activeSpaceAnchorId
            val isSameNonDefaultSpace = anchor.spaceId != IrlSpace.DEFAULT.id && anchor.spaceId == settings.activeSpaceId
            val isLinkedTaskOnly = linkedTaskRunning &&
                (settings.activeSpaceAnchorId == null || settings.activeSpaceAnchorId == anchor.id)

            if (isSameActiveAnchor || isSameNonDefaultSpace || isLinkedTaskOnly) {
                upsertAnchor(updatedAnchor)
                val completedTask = if (linkedTaskRunning) {
                    TaskRules.complete(linkedTask, now)?.also { updateTask(it) }
                } else null
                val previousSpace = settings.activeSpaceId
                updateSettings { current ->
                    current.copy(
                        activeSpaceId = IrlSpace.DEFAULT.id,
                        activeSpaceStartedAt = null,
                        activeSpaceAnchorId = null,
                        activeAnchorTaskId = null,
                    )
                }
                return@inTransaction AnchorTriggerOutcome.ToggledOff(
                    anchor = updatedAnchor,
                    completedTask = completedTask,
                    undoToken = AnchorUndoToken(
                        id = UUID.randomUUID().toString(),
                        anchorId = updatedAnchor.id,
                        anchorLabel = updatedAnchor.label,
                        previousSpaceId = previousSpace,
                        completedTaskId = completedTask?.id,
                        previousTaskStatus = linkedTask?.status,
                        previousTaskDueAt = linkedTask?.dueAt,
                        previousTaskPausedRemainingMillis = linkedTask?.pausedRemainingMillis,
                        expiresAtMillis = now + ANCHOR_UNDO_WINDOW_MILLIS,
                    ),
                )
            }

            upsertAnchor(updatedAnchor)
            val space = IrlSpace.fromId(anchor.spaceId)
            val startedTask = anchor.taskTitle.takeIf { it.isNotBlank() }?.let { title ->
                TaskRules.newTask(title, UUID.randomUUID().toString(), anchor.durationMinutes, now)
                    ?.also { insertTask(it) }
            }
            updateSettings { current ->
                current.copy(
                    activeSpaceId = space.id,
                    activeSpaceStartedAt = now,
                    activeSpaceAnchorId = updatedAnchor.id,
                    activeAnchorTaskId = startedTask?.id,
                )
            }
            AnchorTriggerOutcome.Activated(updatedAnchor, space, startedTask)
        }
    }

    suspend fun undoToggleOff(token: AnchorUndoToken): Boolean = store.inTransaction {
        if (now > token.expiresAtMillis) return@inTransaction false
        if (anchor(token.anchorId) == null) return@inTransaction false
        val restoredTaskId = token.completedTaskId?.let { taskId ->
            val currentTask = task(taskId)
            val previousStatus = token.previousTaskStatus
            if (currentTask != null && currentTask.status == TaskStatus.COMPLETED && previousStatus != null) {
                val restored = when (previousStatus) {
                    TaskStatus.PAUSED -> currentTask.copy(
                        status = TaskStatus.PAUSED,
                        dueAt = null,
                        completedAt = null,
                        pausedRemainingMillis = token.previousTaskPausedRemainingMillis,
                    )
                    TaskStatus.ACTIVE -> currentTask.copy(
                        status = if ((token.previousTaskDueAt ?: 0L) <= now) TaskStatus.ELAPSED else TaskStatus.ACTIVE,
                        dueAt = token.previousTaskDueAt,
                        completedAt = null,
                        pausedRemainingMillis = null,
                    )
                    TaskStatus.ELAPSED -> currentTask.copy(
                        status = TaskStatus.ELAPSED,
                        dueAt = token.previousTaskDueAt,
                        completedAt = null,
                        pausedRemainingMillis = null,
                    )
                    else -> null
                }
                restored?.let {
                    updateTask(it)
                    it.id
                }
            } else null
        }
        updateSettings { current ->
            current.copy(
                activeSpaceId = IrlSpace.fromId(token.previousSpaceId).id,
                activeSpaceStartedAt = now,
                activeSpaceAnchorId = token.anchorId,
                activeAnchorTaskId = restoredTaskId,
            )
        }
        true
    }

    companion object {
        const val ANCHOR_DEBOUNCE_MILLIS = 5_000L
        const val ANCHOR_UNDO_WINDOW_MILLIS = 8_000L
    }
}
