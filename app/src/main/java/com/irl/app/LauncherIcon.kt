package com.irl.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

import com.irl.app.data.LauncherStyle

internal fun Context.applyLauncherIcon(style: LauncherStyle) {
    val manager = packageManager
    val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    val disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    val flags = PackageManager.DONT_KILL_APP
    val target = (listOf(style) + (LauncherStyle.entries - style)).associate {
        ComponentName(this, "$packageName.${it.alias}") to if (it == style) enabled else disabled
    }
    if (target.all { (component, value) -> manager.getComponentEnabledSetting(component) == value }) return
    if (Build.VERSION.SDK_INT >= 33) {
        manager.setComponentEnabledSettings(
            target.map { (component, value) -> PackageManager.ComponentEnabledSetting(component, value, flags) },
        )
    } else {
        target.forEach { (component, value) -> manager.setComponentEnabledSetting(component, value, flags) }
    }
}
