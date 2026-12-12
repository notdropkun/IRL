package com.irl.app.platform

import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.UserManager

internal interface UsageSource {
    fun events(start: Long, end: Long, trackForeground: Boolean): List<UsageSignal>?
    fun isUnlockedAndInteractive(): Boolean?
    fun launcherPackages(): Set<String> = emptySet()
}

internal class AndroidUsageSource(private val context: Context) : UsageSource {
    override fun launcherPackages(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }.toSet()
    }

    override fun events(start: Long, end: Long, trackForeground: Boolean): List<UsageSignal>? {
        if (context.getSystemService(UserManager::class.java)?.isUserUnlocked == false) return null
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val source = try {
            if (Build.VERSION.SDK_INT >= 35) {
                val query = UsageEventsQuery.Builder(start, end)
                if (trackForeground) {
                    query.setEventTypes(
                        UsageEvents.Event.SCREEN_INTERACTIVE, UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                        UsageEvents.Event.KEYGUARD_SHOWN, UsageEvents.Event.KEYGUARD_HIDDEN,
                        UsageEvents.Event.DEVICE_SHUTDOWN, UsageEvents.Event.DEVICE_STARTUP,
                        UsageEvents.Event.ACTIVITY_RESUMED, UsageEvents.Event.ACTIVITY_PAUSED,
                        UsageEvents.Event.ACTIVITY_STOPPED,
                    )
                } else {
                    query.setEventTypes(
                        UsageEvents.Event.SCREEN_INTERACTIVE, UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                        UsageEvents.Event.KEYGUARD_SHOWN, UsageEvents.Event.KEYGUARD_HIDDEN,
                        UsageEvents.Event.DEVICE_SHUTDOWN, UsageEvents.Event.DEVICE_STARTUP,
                    )
                }
                manager.queryEvents(query.build())
            } else manager.queryEvents(start, end)
        } catch (_: SecurityException) {
            return null
        } ?: return null
        val event = UsageEvents.Event()
        return buildList {
            while (source.hasNextEvent() && source.getNextEvent(event)) {
                val signal = when (event.eventType) {
                    UsageEvents.Event.SCREEN_INTERACTIVE -> Signal.DISPLAY_ON
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> Signal.DISPLAY_OFF
                    UsageEvents.Event.KEYGUARD_SHOWN -> Signal.LOCKED
                    UsageEvents.Event.KEYGUARD_HIDDEN -> Signal.UNLOCKED
                    UsageEvents.Event.DEVICE_SHUTDOWN -> Signal.SHUTDOWN
                    UsageEvents.Event.DEVICE_STARTUP -> Signal.STARTUP
                    UsageEvents.Event.ACTIVITY_RESUMED -> if (trackForeground) Signal.APP_RESUMED else null
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> if (trackForeground) Signal.APP_PAUSED else null
                    else -> null
                }
                if (signal != null) {
                    val activitySignal = signal == Signal.APP_PAUSED || signal == Signal.APP_RESUMED
                    add(UsageSignal(
                        event.timeStamp,
                        signal,
                        event.packageName.takeIf { activitySignal },
                        event.className.takeIf { activitySignal },
                    ))
                }
            }
        }
    }

    override fun isUnlockedAndInteractive(): Boolean? {
        val power = context.getSystemService(PowerManager::class.java) ?: return null
        val keyguard = context.getSystemService(KeyguardManager::class.java) ?: return null
        return power.isInteractive && !keyguard.isKeyguardLocked
    }

}
