package com.irl.app.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.irl.app.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal sealed interface UpdateCheckOutcome {
    data class UpToDate(val version: String) : UpdateCheckOutcome
    data class ReadyToInstall(val version: String, val apkFile: File) : UpdateCheckOutcome
    data class Error(val message: String) : UpdateCheckOutcome
}

internal data class ApkAsset(val name: String, val downloadUrl: String)

internal object AppUpdater {
    private const val UPDATES_DIR = "app-updates"
    private const val APK_FILE_NAME = "irl-update.apk"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000

    fun apiUrlFromReleaseUrl(releaseUrl: String): String? {
        val clean = releaseUrl.trim()
        val match = Regex("^https://github\\.com/([^/]+)/([^/]+)/releases(?:/latest)?/?$").find(clean)
            ?: return null
        val (owner, repo) = match.destructured
        return "https://api.github.com/repos/$owner/$repo/releases/latest"
    }

    fun parseVersionParts(raw: String): List<Int>? {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        if (trimmed.isEmpty()) return null
        val segments = trimmed.split('.')
        val numbers = segments.map { it.toIntOrNull() ?: return null }
        return numbers.ifEmpty { null }
    }

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val left = parseVersionParts(candidate) ?: return false
        val right = parseVersionParts(current) ?: return false
        val size = maxOf(left.size, right.size)
        for (i in 0 until size) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l > r
        }
        return false
    }

    fun selectApkAsset(assets: List<ApkAsset>, isCreator: Boolean): ApkAsset? {
        val apks = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.startsWith("https://")
        }
        if (apks.isEmpty()) return null
        return if (isCreator) {
            apks.firstOrNull { it.name.contains("creator", ignoreCase = true) }
                ?: apks.firstOrNull { it.name.contains("release", ignoreCase = true) }
                ?: apks.first()
        } else {
            apks.firstOrNull {
                it.name.contains("consumer", ignoreCase = true) &&
                    it.name.contains("release", ignoreCase = true)
            } ?: apks.firstOrNull {
                !it.name.contains("creator", ignoreCase = true) &&
                    !it.name.contains("androidTest", ignoreCase = true)
            } ?: apks.first()
        }
    }

    suspend fun checkAndDownloadLatest(
        context: Context,
        releaseUrl: String = BuildConfig.GITHUB_RELEASE_URL,
        currentVersion: String = BuildConfig.VERSION_NAME,
        isCreator: Boolean = BuildConfig.CREATOR_EDITION,
        onProgress: (Float) -> Unit,
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val apiUrl = apiUrlFromReleaseUrl(releaseUrl)
            ?: return@withContext UpdateCheckOutcome.Error("No GitHub repository is configured for updates.")

        val releaseJson = try {
            fetchText(apiUrl)
        } catch (error: Exception) {
            return@withContext UpdateCheckOutcome.Error(
                error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not reach GitHub releases.",
            )
        }

        val root = runCatching { JSONObject(releaseJson) }.getOrNull()
            ?: return@withContext UpdateCheckOutcome.Error("Invalid release metadata returned by GitHub.")
        val tagName = root.optString("tag_name").trim()
        val displayVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { currentVersion }
        if (!isNewerVersion(tagName, currentVersion)) {
            return@withContext UpdateCheckOutcome.UpToDate(currentVersion)
        }

        val assetsArray = root.optJSONArray("assets")
        val assets = buildList {
            if (assetsArray != null) {
                for (i in 0 until assetsArray.length()) {
                    val obj = assetsArray.optJSONObject(i) ?: continue
                    val name = obj.optString("name")
                    val url = obj.optString("browser_download_url")
                    if (name.isNotBlank() && url.isNotBlank()) add(ApkAsset(name, url))
                }
            }
        }
        val selected = selectApkAsset(assets, isCreator)
            ?: return@withContext UpdateCheckOutcome.Error("Release $displayVersion has no APK attached yet.")

        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val apkFile = File(updatesDir, APK_FILE_NAME)
        val tempFile = File(updatesDir, "$APK_FILE_NAME.part")
        return@withContext try {
            downloadFile(selected.downloadUrl, tempFile, onProgress)
            if (apkFile.exists()) apkFile.delete()
            if (!tempFile.renameTo(apkFile)) {
                tempFile.copyTo(apkFile, overwrite = true)
                tempFile.delete()
            }
            if (!apkFile.isFile || apkFile.length() == 0L) {
                UpdateCheckOutcome.Error("Downloaded update file was empty.")
            } else {
                UpdateCheckOutcome.ReadyToInstall(displayVersion, apkFile)
            }
        } catch (error: Exception) {
            tempFile.delete()
            UpdateCheckOutcome.Error(
                error.localizedMessage?.takeIf { it.isNotBlank() } ?: "APK download failed.",
            )
        }
    }

    fun launchInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permissionIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(permissionIntent)
                InstallLaunchResult.NeedsUnknownSourcePermission
            }.getOrElse { InstallLaunchResult.Failed("Open Android Settings and allow IRL to install unknown apps.") }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        }.getOrElse {
            InstallLaunchResult.Failed("Could not open Android's package installer.")
        }
    }

    private fun fetchText(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "IRL-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("GitHub returned HTTP $code.")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadFile(urlString: String, target: File, onProgress: (Float) -> Unit) {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "IRL-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Download failed with HTTP $code.")
            val total = connection.contentLengthLong
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)
            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
        } finally {
            connection.disconnect()
        }
    }
}

internal sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data object NeedsUnknownSourcePermission : InstallLaunchResult
    data class Failed(val message: String) : InstallLaunchResult
}
