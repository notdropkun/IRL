package com.irl.app.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.irl.app.MainActivity
import com.irl.app.R
import com.irl.app.data.IrlSpace
import com.irl.app.data.LauncherStyle
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus

internal object RitualShortcuts {
    private const val DYNAMIC_SPACE_ID = "irl_dynamic_space"
    private const val DYNAMIC_TASK_ID = "irl_dynamic_task"

    fun activeLauncherComponent(context: Context, style: LauncherStyle): ComponentName =
        ComponentName(context, "com.irl.app.${style.alias}")

    fun sync(
        context: Context,
        style: LauncherStyle,
        activeSpace: IrlSpace,
        activeTask: Task?,
    ) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val activityComponent = activeLauncherComponent(context, style)
        val shortcuts = buildShortcuts(context, activityComponent, activeSpace, activeTask)
        runCatching {
            manager.dynamicShortcuts = shortcuts
        }
    }

    internal fun buildShortcuts(
        context: Context,
        activityComponent: ComponentName,
        activeSpace: IrlSpace,
        activeTask: Task?,
    ): List<ShortcutInfo> {
        val spaceTitle = if (activeSpace != IrlSpace.DEFAULT) {
            "${activeSpace.label} active"
        } else {
            "Spaces & Anchors"
        }
        val spaceShortcut = ShortcutInfo.Builder(context, DYNAMIC_SPACE_ID)
            .setShortLabel(spaceTitle.take(18))
            .setLongLabel(if (activeSpace != IrlSpace.DEFAULT) "Manage ${activeSpace.label} Space" else "Switch Space or scan Anchor")
            .setIcon(Icon.createWithResource(context, R.drawable.irl_notification_icon))
            .setActivity(activityComponent)
            .setIntent(
                Intent(Intent.ACTION_VIEW, null, context, MainActivity::class.java).apply {
                    putExtra("irl_destination", "spaces")
                },
            )
            .build()

        val taskShortcut = activeTask?.takeIf {
            it.status in setOf(TaskStatus.ACTIVE, TaskStatus.PAUSED, TaskStatus.ELAPSED)
        }?.let { task ->
            ShortcutInfo.Builder(context, DYNAMIC_TASK_ID)
                .setShortLabel(task.title.take(18))
                .setLongLabel("Open ${task.title}")
                .setIcon(Icon.createWithResource(context, R.drawable.irl_notification_icon))
                .setActivity(activityComponent)
                .setIntent(
                    Intent(Intent.ACTION_VIEW, null, context, MainActivity::class.java).apply {
                        putExtra("irl_destination", "tasks")
                    },
                )
                .build()
        }

        return listOfNotNull(spaceShortcut, taskShortcut)
    }
}
