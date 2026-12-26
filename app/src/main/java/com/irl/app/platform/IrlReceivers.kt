package com.irl.app.platform

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException

class TaskNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in allowedActions) return
        val uri = intent.data ?: return
        if (uri.scheme != "irl" || uri.authority != "delivery") return
        val segments = uri.pathSegments
        val id = segments.firstOrNull()?.takeIf(taskIdPattern::matches) ?: return
        if (action == Delivery.RADAR_FEEDBACK) {
            if (segments.size != 4) return
            val pattern = RadarPattern.entries.firstOrNull { it.name == segments[1] } ?: return
            val variantKey = segments[2].takeIf(variantKeyPattern::matches) ?: return
            val helpfulFlag = segments[3].takeIf { it == "0" || it == "1" } ?: return
            val platform = (context.applicationContext as? PlatformOwner)?.platform ?: return
            val result = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    withTimeout(8_000) {
                        platform.receiveRadarFeedback(pattern, variantKey, helpful = helpfulFlag == "1")
                    }
                } catch (failure: IOException) {
                    Log.w("IrlReceiver", "Radar feedback could not read local data", failure)
                } finally {
                    result.finish()
                }
            }
            return
        }
        val minutes = if (action == Delivery.START) {
            if (segments.size != 2) return
            segments[1].toIntOrNull()?.takeIf(::isNotificationDuration) ?: return
        } else {
            if (segments.size != 1) return
            null
        }
        val reply = if (action == Delivery.REPLY) {
            RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Delivery.REPLY_KEY) ?: return
        } else null
        val platform = (context.applicationContext as? PlatformOwner)?.platform ?: return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8_000) { platform.receive(action, id, minutes, reply) }
            } catch (failure: IOException) {
                Log.w("IrlReceiver", "Task action could not read local data", failure)
            } finally {
                result.finish()
            }
        }
    }

    private companion object {
        val taskIdPattern = Regex("[0-9a-fA-F-]{36}")
        val variantKeyPattern = Regex("[A-Za-z0-9_|:-]{1,64}")
        val allowedActions = setOf(Delivery.REPLY, Delivery.START, Delivery.COMPLETE, Delivery.COMPLETE_AND_LOCK,
            Delivery.EXTEND, Delivery.CANCEL,
            Delivery.DISMISS, Delivery.DISMISS_ACTIVE_TASK, Delivery.RESTORE_TASK, Delivery.DISMISS_DRAFT, Delivery.TIMER,
            Delivery.DISMISS_OVERALL, Delivery.DISMISS_APP, Delivery.RADAR_FEEDBACK)
    }
}

class AwarenessSampleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SAMPLE_ACTION) return
        finishAwareness(context, screenOff = false, fromAlarm = true)
    }

    companion object {
        internal const val SAMPLE_ACTION = "com.irl.app.action.SAMPLE_AWARENESS"
    }
}

internal class AwarenessDisplayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val screenOff = when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> true
            Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT, Intent.ACTION_DATE_CHANGED -> false
            else -> return
        }
        finishAwareness(context, screenOff, fromAlarm = false)
    }
}

private fun BroadcastReceiver.finishAwareness(context: Context, screenOff: Boolean, fromAlarm: Boolean) {
    val platform = (context.applicationContext as? PlatformOwner)?.platform ?: return
    val result = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            withTimeout(8_000) { platform.awarenessOpportunity(screenOff, fromAlarm) }
        } catch (_: TimeoutCancellationException) {
            platform.recordAwarenessError("Awareness receiver exceeded its processing budget")
        } catch (failure: IOException) {
            platform.recordAwarenessError("Awareness receiver could not read local data")
            Log.w("IrlAwareness", "Could not refresh screen-time awareness", failure)
        } finally {
            result.finish()
        }
    }
}

class PlatformRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in rescheduleActions) return
        val result = goAsync()
        val request = OneTimeWorkRequestBuilder<ReconcileWorker>().build()
        val operation = WorkManager.getInstance(context).enqueueUniqueWork("irl.system-reconcile",
            ExistingWorkPolicy.REPLACE, request)
        operation.result.addListener({ result.finish() }, ContextCompat.getMainExecutor(context))
    }

    private companion object {
        val rescheduleActions = buildSet {
            addAll(listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ))
            if (Build.VERSION.SDK_INT >= 31) {
                add(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
            }
        }
    }
}

class ReconcileWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val platform = (applicationContext as? PlatformOwner)?.platform ?: return Result.failure()
        return try {
            platform.reconcile()
            Result.success()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: IOException) {
            platform.recordAwarenessError("Background reconciliation could not read local data")
            Log.w("IrlWorker", "Reconciliation could not read local data", failure)
            Result.retry()
        }
    }
}
