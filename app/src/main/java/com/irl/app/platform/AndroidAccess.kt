package com.irl.app.platform

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat

class AndroidAccess(private val context: Context) {
    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun canNotify(): Boolean {
        val permission = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permission &&
            context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true
    }

    fun hasExactAlarms(): Boolean = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    fun isBatteryRestricted(): Boolean =
        context.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted == true

    fun hasOverlayAccess(): Boolean = Settings.canDrawOverlays(context)

    fun isAccessibilityServiceEnabled(): Boolean {
        val expected = ComponentName(context, IrlAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }

    val accessibilitySettingsIntent get() = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    val overlaySettingsIntent get() = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.fromParts("package", context.packageName, null),
    )

    val usageSettingsIntent get() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    val notificationSettingsIntent get() = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    val exactAlarmSettingsIntent get() = if (Build.VERSION.SDK_INT >= 31) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(appUri)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(appUri)
    }
    val batterySettingsIntent get() = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    private val appUri get() = Uri.fromParts("package", context.packageName, null)
}
