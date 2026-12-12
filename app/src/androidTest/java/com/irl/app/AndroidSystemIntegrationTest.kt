package com.irl.app

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import com.irl.app.platform.AndroidAccess
import com.irl.app.platform.AndroidUsageSource
import com.irl.app.platform.Signal
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class AndroidSystemIntegrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as IrlApplication

    @Test
    fun usageAccessTracksRealActivityResumeFromAndroid() = runBlocking {
        val access = AndroidAccess(app)
        val query = "cmd appops get ${app.packageName} GET_USAGE_STATS"
        val originalMode = Regex("""GET_USAGE_STATS: (\w+)""").find(shell(query))
            ?.groupValues?.get(1) ?: "default"
        val setMode = "cmd appops set ${app.packageName} GET_USAGE_STATS"
        try {
            shell("$setMode ignore")
            assertFalse(access.hasUsageAccess())
            shell("$setMode allow")
            assertTrue(access.hasUsageAccess())
            val start = System.currentTimeMillis()
            val source = AndroidUsageSource(app)
            ActivityScenario.launch(MainActivity::class.java).use {
                withTimeout(30_000) {
                    while (source.events(start, System.currentTimeMillis(), trackForeground = true)
                            .orEmpty().none {
                                it.signal == Signal.APP_RESUMED && it.app == app.packageName
                            }
                    ) delay(250)
                }
            }
        } finally {
            shell("$setMode $originalMode")
        }
    }

    @Test
    fun startingTwiceKeepsOnePeriodicWorker() = runBlocking {
        app.platform.start()
        app.platform.start()
        val manager = WorkManager.getInstance(app)
        val work = withTimeout(30_000) {
            manager.getWorkInfosForUniqueWorkFlow("irl.periodic-reconcile")
                .first { infos -> infos.any { !it.state.isFinished } }
        }
        assertEquals(1, work.count { !it.state.isFinished })
    }

    private fun shell(command: String): String =
        instrumentation.uiAutomation.executeShellCommand(command).use { result ->
            FileInputStream(result.fileDescriptor).bufferedReader().readText()
        }
}
