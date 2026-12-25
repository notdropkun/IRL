package com.irl.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irl.app.platform.AndroidAccess
import com.irl.app.ui.IrlAction
import com.irl.app.ui.IrlApp

class MainActivity : ComponentActivity() {
    private val model by viewModels<IrlViewModel>()
    private val access by lazy { AndroidAccess(this) }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { model.refresh() }

    private val exportDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(model::exportTo) }

    private val clockChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            model.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null) handleDestination(intent)
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            IrlApp(
                state,
                ::handleAction,
                creatorSettings = VariantFeatures.settingsContent(application as IrlApplication, model),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, clockChanges, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDestination(intent)
    }

    override fun onStop() {
        unregisterReceiver(clockChanges)
        super.onStop()
    }

    private fun handleAction(action: IrlAction) {
        when (action) {
            IrlAction.OpenUsageAccess -> openSystemSettings(access.usageSettingsIntent)
            IrlAction.RequestNotifications -> requestNotifications()
            IrlAction.OpenAccessibilitySettings -> openSystemSettings(access.accessibilitySettingsIntent)
            IrlAction.OpenOverlaySettings -> openSystemSettings(access.overlaySettingsIntent)
            IrlAction.OpenBatterySettings -> openSystemSettings(access.batterySettingsIntent)
            IrlAction.OpenAlarmSettings -> if (Build.VERSION.SDK_INT >= 31) {
                openSystemSettings(access.exactAlarmSettingsIntent)
            }
            IrlAction.ExportData -> exportDocument.launch("irl-data.json")
            else -> model.accept(action)
        }
    }

    private fun handleDestination(intent: Intent) {
        when (intent.getStringExtra("irl_destination")) {
            "tasks" -> model.openTasks()
            "new_task" -> model.openNewTask()
            "spaces" -> model.openSpaces()
            "scan_qr" -> model.openQrScanner()
            "reclaimed_widget" -> model.openReclaimedWidget()
            "settings_reels" -> model.openSettingsReels()
        }
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT < 33) {
            openSystemSettings(access.notificationSettingsIntent)
            return
        }
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val canRequest = ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED &&
            (!model.notificationPromptAttempted || shouldShowRequestPermissionRationale(permission))
        if (canRequest) {
            model.notificationPromptAttempted = true
            notificationPermission.launch(permission)
        } else {
            openSystemSettings(access.notificationSettingsIntent)
        }
    }

    private fun openSystemSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            model.showMessage("This settings page is unavailable on this device.")
        } catch (_: SecurityException) {
            model.showMessage("This settings page is unavailable on this device.")
        }
    }
}
