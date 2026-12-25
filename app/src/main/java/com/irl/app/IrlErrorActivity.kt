package com.irl.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.irl.app.ui.GlassCard
import com.irl.app.ui.HeaderBar
import com.irl.app.ui.HeaderTitle
import com.irl.app.ui.IrlButton
import com.irl.app.ui.IrlIcon
import com.irl.app.ui.IrlTheme
import com.irl.app.ui.Screen
import com.irl.app.ui.SectionLabel
import com.irl.app.ui.UiSettings
import com.irl.app.ui.irlColors
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

internal object IrlDeveloperInfo {
    const val DEVELOPER_NAME = "Advay (notdropkun)"
    const val DEVELOPER_EMAIL = "dropadvaay@gmail.com"
    const val REPO_URL = "https://github.com/notdropkun/IRL"
    const val ISSUES_URL = "https://github.com/notdropkun/IRL/issues"
    const val EMAIL_URI = "mailto:dropadvaay@gmail.com?subject=IRL%20Feedback"

    fun deviceSummary(context: Context): String = buildString {
        val versionName = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
        }.getOrDefault("unknown")
        appendLine("App: ${context.packageName} v$versionName")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        append("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
    }
}

internal object IrlCrashHandler {
    private const val PREFS_NAME = "irl_crash_guard"
    private const val KEY_LAST_CRASH_AT = "last_crash_at"
    private const val LOOP_WINDOW_MS = 4_000L

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is Handler) return
        Thread.setDefaultUncaughtExceptionHandler(Handler(appContext, previous))
    }

    private class Handler(
        private val context: Context,
        private val previous: Thread.UncaughtExceptionHandler?,
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCrashAt = prefs.getLong(KEY_LAST_CRASH_AT, 0L)
            if (now - lastCrashAt < LOOP_WINDOW_MS) {
                previous?.uncaughtException(thread, throwable)
                return
            }
            prefs.edit().putLong(KEY_LAST_CRASH_AT, now).commit()

            val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
            val summary = throwable.localizedMessage?.takeIf { it.isNotBlank() }
                ?: throwable.javaClass.simpleName
            val intent = IrlErrorActivity.createIntent(
                context = context,
                title = "IRL ran into an unexpected error",
                summary = summary,
                details = stack.take(6_000),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            runCatching { context.startActivity(intent) }
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }
}

class IrlErrorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        val title = intent.getStringExtra(EXTRA_ERROR_TITLE) ?: "IRL ran into an unexpected error"
        val summary = intent.getStringExtra(EXTRA_ERROR_SUMMARY) ?: "An unexpected error interrupted this screen."
        val details = intent.getStringExtra(EXTRA_ERROR_DETAILS).orEmpty()

        setContent {
            IrlTheme(UiSettings()) {
                IrlErrorScreen(
                    title = title,
                    summary = summary,
                    details = details,
                    onRestart = {
                        val launch = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        startActivity(launch)
                        finish()
                    },
                    onReport = {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(IrlDeveloperInfo.ISSUES_URL)))
                        }.onFailure { error ->
                            if (error !is ActivityNotFoundException && error !is SecurityException) throw error
                        }
                    },
                    onEmail = {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(IrlDeveloperInfo.EMAIL_URI)))
                        }.onFailure { error ->
                            if (error !is ActivityNotFoundException && error !is SecurityException) throw error
                        }
                    },
                )
            }
        }
    }

    companion object {
        private const val EXTRA_ERROR_TITLE = "irl_error_title"
        private const val EXTRA_ERROR_SUMMARY = "irl_error_summary"
        private const val EXTRA_ERROR_DETAILS = "irl_error_details"

        fun createIntent(
            context: Context,
            title: String,
            summary: String,
            details: String = "",
        ): Intent = Intent(context, IrlErrorActivity::class.java).apply {
            putExtra(EXTRA_ERROR_TITLE, title)
            putExtra(EXTRA_ERROR_SUMMARY, summary)
            putExtra(EXTRA_ERROR_DETAILS, details)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IrlErrorScreen(
    title: String,
    summary: String,
    details: String,
    onRestart: () -> Unit,
    onReport: () -> Unit,
    onEmail: (() -> Unit)? = null,
    restartLabel: String = "Restart IRL",
) {
    val context = LocalContext.current
    val colors = irlColors
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var copiedMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Screen(header = {
        HeaderBar {
            HeaderTitle("Error report")
        }
    }) {
        item(key = "error_summary") {
            GlassCard {
                SectionLabel("Recovered safely")
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                Text(
                    "Your local screen-time history, tasks, and anchors stay saved on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IrlButton(restartLabel, onRestart, filled = true, icon = IrlIcon.Spark)
                    IrlButton(
                        "Copy details",
                        {
                            val payload = buildString {
                                appendLine(IrlDeveloperInfo.deviceSummary(context))
                                appendLine("Error: $summary")
                                if (details.isNotBlank()) {
                                    appendLine()
                                    append(details)
                                }
                            }
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("IRL Error Report", payload))
                            copiedMessage = "Copied diagnostic details to clipboard."
                        },
                        icon = IrlIcon.Share,
                    )
                    IrlButton("Report issue", onReport)
                    if (onEmail != null) {
                        IrlButton("Email developer", onEmail)
                    }
                }
                copiedMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.accentText)
                }
            }
        }
        if (details.isNotBlank()) {
            item(key = "error_details") {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Technical details")
                        IrlButton(
                            if (showDetails) "Hide stack trace" else "Show stack trace",
                            { showDetails = !showDetails },
                        )
                        if (showDetails) {
                            Text(
                                details,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
