package com.irl.app.platform

/** A launchable application that can be selected for app-aware reminders. */
internal data class InstalledApp(
    val packageName: String,
    val label: String,
    val suggestedSocial: Boolean,
)

/** Pure routing and default-selection rules for notification targeting. */
internal object NotificationRouting {
    private val recognizedSocialPackages = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.reddit.frontpage",
        "com.twitter.android",
        "com.x.android",
        "com.instagram.barcelona",
        "com.google.android.youtube",
        "com.google.android.youtube.music",
        "com.google.android.apps.youtube.music",
    )

    fun isSuggestedSocial(packageName: String, category: Int? = null): Boolean =
        packageName in recognizedSocialPackages || category == android.content.pm.ApplicationInfo.CATEGORY_SOCIAL ||
            category == android.content.pm.ApplicationInfo.CATEGORY_VIDEO

    /**
     * Apply suggestions only on the first refresh. Later refreshes retain the exact user's
     * selections, including package choices that are temporarily not installed.
     */
    fun socialSelection(
        installedApps: List<InstalledApp>,
        current: Set<String>,
        initialized: Boolean,
    ): Set<String> = if (initialized) current else installedApps
        .asSequence()
        .filter(InstalledApp::suggestedSocial)
        .map(InstalledApp::packageName)
        .toSet()

    fun shouldPostAppReminder(packageName: String, mutedPackages: Set<String>, socialPackages: Set<String>) =
        packageName !in mutedPackages && packageName in socialPackages

    fun shouldPostHeadsUp(foregroundPackage: String?, mutedPackages: Set<String>) =
        if (foregroundPackage == null) mutedPackages.isEmpty() else foregroundPackage !in mutedPackages
}
