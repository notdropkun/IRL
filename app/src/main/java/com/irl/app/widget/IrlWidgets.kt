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
import com.irl.app.platform.ReelsStore
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class WidgetKind(val provider: Class<out AppWidgetProvider>) {
    DAILY(DailyWidgetProvider::class.java),
    TASK(TaskWidgetProvider::class.java),
    WEEKLY(WeeklyWidgetProvider::class.java),
    HEATMAP(HeatmapWidgetProvider::class.java),
    BENTO(BentoWidgetProvider::class.java),
}

class DailyWidgetProvider : IrlWidgetProvider(WidgetKind.DAILY)
class TaskWidgetProvider : IrlWidgetProvider(WidgetKind.TASK)
class WeeklyWidgetProvider : IrlWidgetProvider(WidgetKind.WEEKLY)
class HeatmapWidgetProvider : IrlWidgetProvider(WidgetKind.HEATMAP)
class BentoWidgetProvider : IrlWidgetProvider(WidgetKind.BENTO)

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
                    WidgetKind.HEATMAP -> {
                        val content = heatmapWidget(
                            repository.widgetHeatmapDays(today, HEATMAP_DAYS),
                            today,
                            zone,
                            AndroidAccess(context).hasUsageAccess(),
                            repository.settingsSnapshot(),
                        )
                        if (!force && published[kind] == content) return
                        manager.updateAppWidget(ids, renderHeatmap(context, content))
                        published[kind] = content
                    }
                    WidgetKind.BENTO -> {
                        val now = System.currentTimeMillis()
                        val settings = repository.settingsSnapshot()
                        val reels = ReelsStore(context).read(now)
                        val content = bentoWidget(
                            days = repository.widgetDays(today),
                            today = today,
                            zone = zone,
                            access = AndroidAccess(context).hasUsageAccess(),
                            settings = settings,
                            tasks = repository.widgetTasks(),
                            now = now,
                            reels = reels,
                        )
                        if (!force && published[kind] == content) return
                        manager.updateAppWidget(ids, renderBento(context, content))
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

    private const val HEATMAP_DAYS = 70
    private const val HEATMAP_COLS = 10
    private const val HEATMAP_ROWS = 7

    private fun renderHeatmap(context: Context, content: HeatmapWidgetContent): RemoteViews =
        RemoteViews(context.packageName, R.layout.irl_widget_heatmap).apply {
            setTextViewText(R.id.widget_heatmap_label, content.label)
            setTextViewText(R.id.widget_heatmap_summary, content.summary)
            setTextViewText(R.id.widget_heatmap_goal, content.goalLabel)
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            setImageViewBitmap(R.id.widget_heatmap_image, drawHeatmapBitmap(content.cells, night))
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, 45, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }

    private fun drawHeatmapBitmap(cells: List<HeatmapCell>, night: Boolean): Bitmap {
        val width = 760
        val height = 270
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palette = if (night) {
            intArrayOf(
                0x26FFFFFF, // 0: no data
                0xFF2F495E.toInt(), // 1: < 50% goal
                0xFF527D9E.toInt(), // 2: 50–99%
                0xFF93B3CC.toInt(), // 3: 100–149%
                0xFFE08A6E.toInt(), // 4: >= 150%
            )
        } else {
            intArrayOf(
                0x1A314254, // 0: no data
                0xFFD4E2EE.toInt(), // 1: < 50% goal
                0xFF98B5D1.toInt(), // 2: 50–99%
                0xFF5A7894.toInt(), // 3: 100–149%
                0xFFC9684B.toInt(), // 4: >= 150%
            )
        }
        val todayRingColor = if (night) 0xFFF3F6FA.toInt() else 0xFF151C24.toInt()
        val labelColor = if (night) 0x99B4C1CF.toInt() else 0x99314254.toInt()

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        val dayLabels = arrayOf("M", "T", "W", "T", "F", "S", "S")
        val labelGutter = 34f
        val gap = 10f
        val usableW = width - labelGutter - gap * (HEATMAP_COLS - 1)
        val usableH = height - gap * (HEATMAP_ROWS - 1) - 8f
        val cellSize = minOf(usableW / HEATMAP_COLS, usableH / HEATMAP_ROWS)
        val gridW = HEATMAP_COLS * cellSize + (HEATMAP_COLS - 1) * gap
        val gridH = HEATMAP_ROWS * cellSize + (HEATMAP_ROWS - 1) * gap
        val startX = labelGutter + ((width - labelGutter - gridW) / 2f).coerceAtLeast(0f)
        val startY = ((height - gridH) / 2f).coerceAtLeast(0f)
        val radius = cellSize * 0.28f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = todayRingColor
        }
        val rect = RectF()
        for (row in 0 until HEATMAP_ROWS) {
            val cy = startY + row * (cellSize + gap) + cellSize * 0.68f
            canvas.drawText(dayLabels[row], startX * 0.42f, cy, labelPaint)
        }
        // Columns run left-to-right (oldest week -> current week), rows top-to-bottom (Mon -> Sun).
        cells.forEachIndexed { idx, cell ->
            val col = idx / HEATMAP_ROWS
            val row = idx % HEATMAP_ROWS
            if (col >= HEATMAP_COLS) return@forEachIndexed
            val left = startX + col * (cellSize + gap)
            val top = startY + row * (cellSize + gap)
            rect.set(left, top, left + cellSize, top + cellSize)
            fillPaint.color = palette[cell.level.coerceIn(0, palette.lastIndex)]
            canvas.drawRoundRect(rect, radius, radius, fillPaint)
            if (cell.isToday) {
                rect.inset(1.5f, 1.5f)
                canvas.drawRoundRect(rect, radius, radius, strokePaint)
            }
        }
        return bmp
    }

    private fun renderBento(context: Context, content: BentoWidgetContent): RemoteViews =
        RemoteViews(context.packageName, R.layout.irl_widget_bento).apply {
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            setTextViewText(R.id.widget_bento_time, content.timeText)
            setTextViewText(R.id.widget_bento_goal, content.goalText)
            setTextViewText(R.id.widget_bento_daily_detail, content.dailyDetail)
            setViewVisibility(R.id.widget_bento_daily_detail, if (content.dailyDetail.isEmpty()) View.GONE else View.VISIBLE)
            setImageViewBitmap(R.id.widget_bento_ring, drawProgressRingBitmap(content.goalFraction, night))

            setTextViewText(R.id.widget_bento_status_label, content.statusLabel)
            setTextViewText(R.id.widget_bento_status_value, content.statusValue)

            val openHome = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            setOnClickPendingIntent(
                R.id.widget_bento_daily_tile,
                PendingIntent.getActivity(context, 46, openHome, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val openStatus = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", if (content.statusOpensReels) "settings_reels" else "spaces")
            }
            setOnClickPendingIntent(
                R.id.widget_bento_status_tile,
                PendingIntent.getActivity(context, 47, openStatus, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val openTasks = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "tasks")
            }
            setOnClickPendingIntent(
                R.id.widget_bento_tasks_tile,
                PendingIntent.getActivity(context, 48, openTasks, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val newTask = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "new_task")
            }
            setOnClickPendingIntent(
                R.id.widget_bento_add_task,
                PendingIntent.getActivity(context, 49, newTask, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )

            setViewVisibility(R.id.widget_bento_tasks_empty, if (content.tasks.isEmpty()) View.VISIBLE else View.GONE)
            val rows = listOf(
                Triple(R.id.widget_bento_task_row_0, R.id.widget_bento_task_check_0, R.id.widget_bento_task_title_0 to R.id.widget_bento_task_meta_0),
                Triple(R.id.widget_bento_task_row_1, R.id.widget_bento_task_check_1, R.id.widget_bento_task_title_1 to R.id.widget_bento_task_meta_1),
            )
            rows.forEachIndexed { index, (rowId, checkId, textIds) ->
                val item = content.tasks.getOrNull(index)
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
