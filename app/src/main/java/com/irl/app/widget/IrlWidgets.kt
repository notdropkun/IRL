package com.irl.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
    private val published = mutableMapOf<WidgetKind, WidgetContent>()

    suspend fun update(context: Context, repository: IrlRepository, kind: WidgetKind, force: Boolean = false) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        updates.withLock {
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.provider))
            if (ids.isEmpty()) return
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val content = when (kind) {
                WidgetKind.TASK -> taskWidget(repository.widgetTask(), System.currentTimeMillis())
                WidgetKind.DAILY -> dailyWidget(repository.widgetDays(today), today, zone,
                    AndroidAccess(context).hasUsageAccess(), repository.settingsSnapshot())
                WidgetKind.WEEKLY -> weeklyWidget(repository.widgetWeek(today),
                    !repository.settingsSnapshot().hideComparisons, AndroidAccess(context).hasUsageAccess())
            }
            if (!force && published[kind] == content) return
            try {
                manager.updateAppWidget(ids, render(context, content, kind == WidgetKind.TASK,
                    openReclaimed = kind == WidgetKind.WEEKLY))
                published[kind] = content
            } catch (failure: IllegalStateException) {
                Log.w("IrlWidgets", "Widget host unavailable", failure)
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
