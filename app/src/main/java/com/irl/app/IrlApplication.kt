package com.irl.app

import android.app.Application
import android.util.Log
import com.irl.app.data.IrlRepository
import com.irl.app.data.IrlSpace
import com.irl.app.platform.IrlPlatform
import com.irl.app.platform.PlatformOwner
import com.irl.app.platform.RitualShortcuts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class IrlApplication : Application(), PlatformOwner {
    val repository by lazy { IrlRepository(this) }
    override val platform by lazy { IrlPlatform(this, repository) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        IrlCrashHandler.install(this)
        platform.start()
        scope.launch {
            VariantFeatures.launcherIconState(this@IrlApplication, repository.settings).distinctUntilChanged().collect { style ->
                try {
                    applyLauncherIcon(style)
                    val settings = repository.settingsSnapshot()
                    RitualShortcuts.sync(
                        this@IrlApplication,
                        style,
                        IrlSpace.fromId(settings.activeSpaceId),
                        repository.widgetTask(),
                    )
                } catch (error: SecurityException) {
                    Log.w("IrlApplication", "Android prevented changing the launcher icon", error)
                }
            }
        }
    }
}
