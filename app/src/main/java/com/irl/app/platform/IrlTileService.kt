package com.irl.app.platform

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.irl.app.IrlApplication
import com.irl.app.MainActivity
import com.irl.app.data.IrlSpace
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class TileDisplayState(
    val state: Int,
    val label: String,
    val subtitle: String,
)

internal object TileStateFormatter {
    fun format(
        space: IrlSpace,
        activeTask: Task?,
        todayEligibleMillis: Long?,
        usageGranted: Boolean,
        nowMillis: Long,
    ): TileDisplayState {
        val isActive = space != IrlSpace.DEFAULT || activeTask != null
        val state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        val label = if (space != IrlSpace.DEFAULT) space.label else "IRL"
        val subtitle = when {
            activeTask != null -> when (activeTask.status) {
                TaskStatus.ELAPSED -> "Timer elapsed"
                TaskStatus.PAUSED -> "Task paused"
                TaskStatus.ACTIVE -> {
                    val dueAt = activeTask.dueAt
                    if (dueAt != null && dueAt > nowMillis) {
                        val remainingMin = ((dueAt - nowMillis + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                        "$remainingMin min left"
                    } else {
                        "Timer elapsed"
                    }
                }
                else -> "Focus active"
            }
            space != IrlSpace.DEFAULT -> "${space.label} active"
            usageGranted && todayEligibleMillis != null -> "${formatAwarenessTime(todayEligibleMillis)} today"
            else -> "Tap to open"
        }
        return TileDisplayState(state = state, label = label, subtitle = subtitle)
    }
}

class IrlTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val app = application as? IrlApplication ?: return
        val tile = qsTile ?: return
        serviceScope.launch {
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone).toString()
            val settings = app.repository.settingsSnapshot()
            val space = IrlSpace.fromId(settings.activeSpaceId)
            val activeTask = app.repository.widgetTask()
                ?.takeIf { it.status in setOf(TaskStatus.ACTIVE, TaskStatus.ELAPSED, TaskStatus.PAUSED) }
            val todayMillis = app.repository.widgetDays(LocalDate.now(zone))
                .firstOrNull { it.date == today && it.zoneId == zone.id }
                ?.eligibleMillis
            val display = TileStateFormatter.format(
                space = space,
                activeTask = activeTask,
                todayEligibleMillis = todayMillis,
                usageGranted = AndroidAccess(this@IrlTileService).hasUsageAccess(),
                nowMillis = now,
            )
            withContext(Dispatchers.Main) {
                tile.state = display.state
                tile.label = display.label
                tile.subtitle = display.subtitle
                runCatching { tile.updateTile() }
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val openAction = {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "spaces")
            }
            if (Build.VERSION.SDK_INT >= 34) {
                val pending = PendingIntent.getActivity(
                    this,
                    81,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pending)
            } else {
                startLegacyActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun(openAction) else openAction()
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startLegacyActivityAndCollapse(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                requestListeningState(appContext, ComponentName(appContext, IrlTileService::class.java))
            }
        }
    }
}
