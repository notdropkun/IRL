package com.irl.app.platform

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutManager
import android.os.Build
import android.service.quicksettings.Tile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irl.app.AnchorActivity
import com.irl.app.TilePreferencesActivity
import com.irl.app.data.IrlSpace
import com.irl.app.data.LauncherStyle
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TileAndShortcutAndroidTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun tileServiceAndPreferencesResolveInManifestAndFormatStates() {
        val pm = context.packageManager
        val tileService = pm.getServiceInfo(
            ComponentName(context, IrlTileService::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(tileService.exported)
        assertEquals(android.Manifest.permission.BIND_QUICK_SETTINGS_TILE, tileService.permission)
        assertEquals(true, tileService.metaData?.getBoolean("android.service.quicksettings.ACTIVE_TILE"))

        val prefsActivities = pm.queryIntentActivities(
            Intent("android.service.quicksettings.action.QS_TILE_PREFERENCES").setPackage(context.packageName),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        assertTrue(prefsActivities.any { it.activityInfo.name == TilePreferencesActivity::class.java.name })

        val anchorViewActivities = pm.queryIntentActivities(
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("irl://anchor/123e4567-e89b-42d3-a456-426614174000"))
                .setPackage(context.packageName),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        assertTrue(anchorViewActivities.any { it.activityInfo.name == AnchorActivity::class.java.name })

        val idle = TileStateFormatter.format(
            space = IrlSpace.DEFAULT,
            activeTask = null,
            todayEligibleMillis = 42 * 60_000L,
            usageGranted = true,
            nowMillis = 10_000L,
        )
        assertEquals(Tile.STATE_INACTIVE, idle.state)
        assertEquals("IRL", idle.label)
        assertTrue(idle.subtitle.contains("42"))

        val runningTask = Task(
            id = "task-1",
            title = "Focus",
            durationMinutes = 25,
            createdAt = 1_000L,
            startedAt = 1_000L,
            dueAt = 10_000L + 15 * 60_000L,
            status = TaskStatus.ACTIVE,
        )
        val active = TileStateFormatter.format(
            space = IrlSpace.DEEP_FOCUS,
            activeTask = runningTask,
            todayEligibleMillis = 42 * 60_000L,
            usageGranted = true,
            nowMillis = 10_000L,
        )
        assertEquals(Tile.STATE_ACTIVE, active.state)
        assertEquals(IrlSpace.DEEP_FOCUS.label, active.label)
        assertEquals("15 min left", active.subtitle)
    }

    @Test
    fun staticAndDynamicShortcutsBindAcrossAllThreeLauncherAliases() {
        val pm = context.packageManager
        for (style in LauncherStyle.entries) {
            val component = RitualShortcuts.activeLauncherComponent(context, style)
            @Suppress("DEPRECATION")
            val info = pm.getActivityInfo(
                component,
                PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS,
            )
            assertNotNull(info.metaData)
            assertTrue((info.metaData?.getInt("android.app.shortcuts") ?: 0) != 0)

            val dynamic = RitualShortcuts.buildShortcuts(
                context = context,
                activityComponent = component,
                activeSpace = IrlSpace.STUDY,
                activeTask = null,
            )
            assertEquals(1, dynamic.size)
            assertEquals(component, dynamic.single().activity)
            assertEquals("Learning active", dynamic.single().shortLabel.toString())
        }

        val manager = context.getSystemService(ShortcutManager::class.java)
        assertNotNull(manager)
        if (Build.VERSION.SDK_INT >= 25) {
            val manifestCount = manager.manifestShortcuts.size
            assertEquals(3, manifestCount)
        }
    }
}
