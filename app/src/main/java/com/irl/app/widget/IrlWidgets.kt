package com.irl.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.irl.app.IrlApplication
import com.irl.app.MainActivity
import com.irl.app.R
import com.irl.app.data.IrlRepository
import com.irl.app.platform.AndroidAccess
import com.irl.app.platform.Delivery
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class WidgetKind(val provider: Class<out AppWidgetProvider>) {
    DAILY(DailyWidgetProvider::class.java), TASK(TaskWidgetProvider::class.java), WEEKLY(WeeklyWidgetProvider::class.java)
}

class DailyWidgetProvider : IrlWidgetProvider(WidgetKind.DAILY)
class TaskWidgetProvider : IrlWidgetProvider(WidgetKind.TASK)
class WeeklyWidgetProvider : IrlWidgetProvider(WidgetKind.WEEKLY)

abstract class IrlWidgetProvider internal constructor(private val kind: WidgetKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as IrlApplication
                IrlWidgets.update(app, app.repository, kind, force = true)
            } finally {
                result.finish()
            }
        }
    }
}

internal object IrlWidgets {
    private val updates = Mutex()
    private val published = mutableMapOf<WidgetKind, Any>()

    suspend fun update(context: Context, repository: IrlRepository, kind: WidgetKind, force: Boolean = false) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        updates.withLock {
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.provider))
            if (ids.isEmpty()) return
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            try {
                when (kind) {
                    WidgetKind.DAILY -> {
                        val content = dailyWidget(
                            repository.widgetDays(today),
                            today,
                            zone,
                            AndroidAccess(context).hasUsageAccess(),
                            repository.settingsSnapshot(),
                        )
                        if (!force && published[kind] == content) return
                        manager.updateAppWidget(ids, renderDaily(context, content))
                        published[kind] = content
                    }
                    WidgetKind.TASK -> {
                        val items = taskListWidget(repository.widgetTasks(), System.currentTimeMillis())
                        if (!force && published[kind] == items) return
                        manager.updateAppWidget(ids, renderTasks(context, items))
                        published[kind] = items
                    }
                    WidgetKind.WEEKLY -> {
                        val content = weeklyWidget(
                            repository.widgetWeek(today),
                            !repository.settingsSnapshot().hideComparisons,
                            AndroidAccess(context).hasUsageAccess(),
                        )
                        if (!force && published[kind] == content) return
                        manager.updateAppWidget(ids, render(context, content, openTasks = false, openReclaimed = true))
                        published[kind] = content
                    }
                }
            } catch (failure: IllegalStateException) {
                Log.w("IrlWidgets", "Widget host unavailable", failure)
            }
        }
    }

    private fun renderDaily(context: Context, content: WidgetContent): RemoteViews =
        RemoteViews(context.packageName, R.layout.irl_widget_daily).apply {
            setTextViewText(R.id.widget_label, content.label)
            setTextViewText(R.id.widget_value, content.value)
            setTextViewText(R.id.widget_detail, content.detail)
            setViewVisibility(R.id.widget_detail, if (content.detail.isEmpty()) View.GONE else View.VISIBLE)
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            setImageViewBitmap(R.id.widget_ring, drawProgressRingBitmap(content.goalFraction ?: 0f, night))
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, 41, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }

    private fun drawProgressRingBitmap(fraction: Float, night: Boolean): Bitmap {
        val size = 160
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = 16f
        val rect = RectF(stroke, stroke, size - stroke, size - stroke)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = if (night) 0x44D2DCE6 else 0x33314254
        }
        val progress = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = if (night) 0xFFD2DCE6.toInt() else 0xFF314254.toInt()
        }
        canvas.drawOval(rect, track)
        val sweep = (fraction.coerceIn(0f, 1f) * 360f)
        if (sweep > 0f) {
            canvas.drawArc(rect, -90f, sweep, false, progress)
        }
        return bmp
    }

    private fun renderTasks(context: Context, items: List<TaskWidgetItem>): RemoteViews =
        RemoteViews(context.packageName, R.layout.irl_widget_tasks).apply {
            val openTasks = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "tasks")
            }
            setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, 42, openTasks, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val newTask = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "new_task")
            }
            setOnClickPendingIntent(
                R.id.widget_add_task,
                PendingIntent.getActivity(context, 44, newTask, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            setViewVisibility(R.id.widget_tasks_empty, if (items.isEmpty()) View.VISIBLE else View.GONE)

            val rows = listOf(
                Triple(R.id.widget_task_row_0, R.id.widget_task_check_0, R.id.widget_task_title_0 to R.id.widget_task_meta_0),
                Triple(R.id.widget_task_row_1, R.id.widget_task_check_1, R.id.widget_task_title_1 to R.id.widget_task_meta_1),
                Triple(R.id.widget_task_row_2, R.id.widget_task_check_2, R.id.widget_task_title_2 to R.id.widget_task_meta_2),
                Triple(R.id.widget_task_row_3, R.id.widget_task_check_3, R.id.widget_task_title_3 to R.id.widget_task_meta_3),
            )
            rows.forEachIndexed { index, (rowId, checkId, textIds) ->
                val item = items.getOrNull(index)
                if (item == null) {
                    setViewVisibility(rowId, View.GONE)
                } else {
                    setViewVisibility(rowId, View.VISIBLE)
                    setTextViewText(textIds.first, item.title)
                    setTextViewText(textIds.second, item.meta)
                    setViewVisibility(textIds.second, if (item.meta.isEmpty()) View.GONE else View.VISIBLE)
                    setOnClickPendingIntent(checkId, Delivery.pending(context, Delivery.COMPLETE, item.id))
                }
            }
        }

    fun render(
        context: Context, content: WidgetContent, openTasks: Boolean, preview: Boolean = false,
        openReclaimed: Boolean = false,
    ): RemoteViews =
        RemoteViews(context.packageName, R.layout.irl_widget).apply {
            setTextViewText(R.id.widget_label, content.label)
            setTextViewText(R.id.widget_value, content.value)
            setTextViewText(R.id.widget_detail, content.detail)
            setViewVisibility(R.id.widget_detail, if (content.detail.isEmpty()) View.GONE else View.VISIBLE)
            val due = content.deadline
            setViewVisibility(R.id.widget_timer, if (due == null) View.GONE else View.VISIBLE)
            if (due != null) {
                setChronometerCountDown(R.id.widget_timer, true)
                setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime() + due - System.currentTimeMillis(), "%s remaining", true)
            } else setChronometer(R.id.widget_timer, 0L, null, false)
            setViewVisibility(R.id.widget_done, if (content.taskId != null) View.VISIBLE else View.GONE)
            if (!preview) {
                val open = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    if (openTasks) putExtra("irl_destination", "tasks")
                    if (openReclaimed) putExtra("irl_destination", "reclaimed_widget")
                }
                val requestCode = when {
                    openTasks -> 42
                    openReclaimed -> 43
                    else -> 41
                }
                setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, requestCode,
                    open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                content.taskId?.let { setOnClickPendingIntent(R.id.widget_done, Delivery.pending(context, Delivery.COMPLETE, it)) }
            }
        }
}
