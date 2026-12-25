package com.irl.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun parsesReleaseApiUrlAndComparesVersions() {
        assertEquals(
            "https://api.github.com/repos/notdropkun/IRL/releases/latest",
            AppUpdater.apiUrlFromReleaseUrl("https://github.com/notdropkun/IRL/releases/latest"),
        )
        assertNull(AppUpdater.apiUrlFromReleaseUrl(""))
        assertNull(AppUpdater.apiUrlFromReleaseUrl("http://github.com/notdropkun/IRL/releases/latest"))

        assertTrue(AppUpdater.isNewerVersion("v1.0.3", "1.0.2"))
        assertTrue(AppUpdater.isNewerVersion("1.1.0", "1.0.9"))
        assertFalse(AppUpdater.isNewerVersion("v1.0.2", "1.0.2"))
        assertFalse(AppUpdater.isNewerVersion("1.0.1", "1.0.2"))
    }

    @Test
    fun selectsExpectedFlavorApkAsset() {
        val assets = listOf(
            ApkAsset("SHA256SUMS.txt", "https://github.com/notdropkun/IRL/releases/download/v1.0.3/SHA256SUMS.txt"),
            ApkAsset("IRL-1.0.3-creator-debug.apk", "https://github.com/notdropkun/IRL/releases/download/v1.0.3/IRL-1.0.3-creator-debug.apk"),
            ApkAsset("IRL-1.0.3-consumer-release.apk", "https://github.com/notdropkun/IRL/releases/download/v1.0.3/IRL-1.0.3-consumer-release.apk"),
        )
        assertEquals(
            "IRL-1.0.3-consumer-release.apk",
            AppUpdater.selectApkAsset(assets, isCreator = false)?.name,
        )
        assertEquals(
            "IRL-1.0.3-creator-debug.apk",
            AppUpdater.selectApkAsset(assets, isCreator = true)?.name,
        )
    }
}
