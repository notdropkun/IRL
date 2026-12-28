package com.irl.app.widget

import android.appwidget.AppWidgetManager
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irl.app.R
import com.irl.app.IrlApplication
import com.irl.app.MainActivity
import com.irl.app.data.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetAndroidTest {
    @Test fun tappingTheWidgetCompletionActionCompletesItsTask() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as IrlApplication
        val task = requireNotNull(app.repository.createTask("Widget tap ${System.nanoTime()}", 5))
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val parent = activity.findViewById<ViewGroup>(android.R.id.content)
                    val views = IrlWidgets.render(activity, taskWidget(task, System.currentTimeMillis()), openTasks = true)
                    val widget = views.apply(activity, parent)
                    parent.addView(widget)
                    assertTrue(widget.findViewById<View>(R.id.widget_done).performClick())
                }
                withTimeout(30_000) {
                    app.repository.tasks.first { tasks -> tasks.any { it.id == task.id && it.status == TaskStatus.COMPLETED } }
                }
                assertNotNull(app.repository.getTask(task.id)?.completedAt)
            }
        } finally {
            app.repository.cancelTask(task.id)
            app.repository.deleteTask(task.id)
            app.platform.refreshTaskNotifications()
        }
    }

    @Test fun androidOffersCurrentHomeScreenWidgetsAndKeepsLegacyTaskRendering() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val registered = AppWidgetManager.getInstance(context).installedProviders
            .filter { it.provider.packageName == context.packageName }
            .map { it.provider.className }.toSet()
        assertEquals(
            setOf(
                DailyWidgetProvider::class.java.name,
                TaskWidgetProvider::class.java.name,
                HeatmapWidgetProvider::class.java.name,
                BentoWidgetProvider::class.java.name,
            ),
            registered,
        )
        instrumentation.runOnMainSync {
            val running = WidgetContent("Active task", "Read", taskId = "sample", deadline = System.currentTimeMillis() + 120_000)
            val view = IrlWidgets.render(context, running, openTasks = true, preview = true).apply(context, null)
            assertEquals("Read", view.findViewById<TextView>(R.id.widget_value).text.toString())
            assertTrue(view.findViewById<Chronometer>(R.id.widget_timer).isCountDown)
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_done).visibility)
            val empty = IrlWidgets.render(context, taskWidget(null, 0), openTasks = true, preview = true)
            empty.reapply(context, view)
            assertEquals(View.GONE, view.findViewById<View>(R.id.widget_timer).visibility)
            assertEquals(View.GONE, view.findViewById<View>(R.id.widget_done).visibility)
        }
    }
}
