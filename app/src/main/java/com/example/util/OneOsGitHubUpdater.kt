package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.rabbitmobility.rabbitai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeMb: Float,
    val publishedAt: String,
    val isNewer: Boolean,
    val normalizedVersion: String = OneOsGitHubUpdater.normalizeVersion(tagName)
)

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

/**
 * Production in-app live auto-updater connected to GitHub Releases (`mahmoud-hooda-dev/Rabbit-AI`).
 * - Compares normalized semantic versions against [BuildConfig.VERSION_NAME]
 * - Downloads `.apk` releases to app-private `Download/Rabbit-AI-update.apk` with live progress
 * - Handles Android 8.0+ (API 26+) `REQUEST_INSTALL_PACKAGES` permission gating & FileProvider install launch
 */
object OneOsGitHubUpdater {
    const val GITHUB_REPO = "mahmoud-hooda-dev/Rabbit-AI"
    const val UPDATE_APK_FILE_NAME = "Rabbit-AI-update.apk"

    val CURRENT_VERSION: String
        get() = installedVersionName()

    private const val TAG = "OneOsGitHubUpdater"
    private const val PREFS_NAME = "oneos_updater_prefs"
    private const val KEY_CUSTOM_REPO = "custom_github_repo"
    private const val KEY_DOWNLOADED_VERSION = "downloaded_update_version"
    private const val LEGACY_PLACEHOLDER_REPO = "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"

    fun installedVersionName(): String {
        return BuildConfig.VERSION_NAME.trim().ifBlank { "1.0.0" }
    }

    /**
     * Normalizes a GitHub release tag (e.g., `"v2.2.0"` -> `"2.2.0"`).
     */
    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .trim()
    }

    /**
     * Resolves the configured GitHub repository, defaulting to [GITHUB_REPO].
     */
    fun getEffectiveRepo(context: Context? = null): String {
        if (context != null) {
            val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CUSTOM_REPO, null)?.trim()
            if (
                !saved.isNullOrBlank() &&
                saved.contains("/") &&
                !saved.equals(LEGACY_PLACEHOLDER_REPO, ignoreCase = true)
            ) {
                return saved
            }
        }
        return GITHUB_REPO
    }

    /**
     * Sets a custom GitHub repository for updates (persisted in SharedPreferences).
     */
    fun setCustomRepo(context: Context, repo: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val trimmed = repo?.trim()
        if (trimmed.isNullOrBlank() || trimmed.equals(LEGACY_PLACEHOLDER_REPO, ignoreCase = true)) {
            prefs.edit().remove(KEY_CUSTOM_REPO).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_REPO, trimmed).apply()
        }
    }

    /**
     * Pure parser for the GitHub `/releases/latest` JSON payload.
     * Extracts `tag_name`, `body`, and the first asset ending with `.apk`.
     */
    internal fun parseReleaseJson(
        jsonStr: String,
        currentVersion: String = installedVersionName()
    ): GitHubReleaseInfo {
        val root = JSONObject(jsonStr)
        val tagName = root.optString("tag_name", "").trim()
        val normalized = normalizeVersion(tagName)
        val rawTitle = if (root.isNull("name")) "" else root.optString("name", "").trim()
        val title = rawTitle.ifBlank { if (normalized.isNotBlank()) "Rabbit AI v$normalized" else "New Update" }
        val rawBody = if (root.isNull("body")) "" else root.optString("body", "").trim()
        val body = rawBody.ifBlank { "Performance improvements, bug fixes, and latest Rabbit AI upgrades." }
        val publishedAt = if (root.isNull("published_at")) "" else root.optString("published_at", "").trim()

        var downloadUrl: String? = null
        var fileName: String? = null
        var sizeBytes = 0L
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val url = asset.optString("browser_download_url", "").trim()
                    if (url.isNotBlank()) {
                        downloadUrl = url
                        fileName = name
                        sizeBytes = asset.optLong("size", 0L)
                        break
                    }
                }
            }
        }

        val isNewer = normalized.isNotBlank() && isNewerVersion(normalized, currentVersion)

        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = body,
            apkDownloadUrl = downloadUrl,
            apkFileName = fileName,
            apkSizeMb = if (sizeBytes > 0L) sizeBytes / (1024f * 1024f) else 0f,
            publishedAt = publishedAt,
            isNewer = isNewer,
            normalizedVersion = normalized
        )
    }

    /**
     * Fetches the latest release from GitHub Releases API and compares it against [currentVersion].
     */
    suspend fun checkLatestRelease(
        repo: String = GITHUB_REPO,
        currentVersion: String = installedVersionName()
    ): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = repo.trim().trim('/')
            val endpoint = "https://api.github.com/repos/$cleanRepo/releases/latest?t=${System.currentTimeMillis()}"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    useCaches = false
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "RabbitAI-Updater/$currentVersion")
                }

                val responseCode = conn.responseCode
                when {
                    responseCode in 200..299 -> {
                        val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                        parseReleaseJson(jsonStr, currentVersion = currentVersion)
                    }
                    responseCode == 404 -> {
                        throw IllegalStateException("No published releases found for '$cleanRepo' (HTTP 404).")
                    }
                    responseCode == 403 -> {
                        throw IllegalStateException("GitHub API rate limit reached (HTTP 403). Try again later.")
                    }
                    else -> {
                        throw IllegalStateException("Unable to check updates (HTTP $responseCode).")
                    }
                }
            } finally {
                conn?.disconnect()
            }
        }
    }

    /**
     * Compares two numeric semantic version strings (e.g., `"v3.1.0"`, `"3.0.1"`, `"3.0"`).
     * Returns `true` strictly when [remote] is newer than [current].
     */
    fun isNewerVersion(remote: String, current: String): Boolean {
        fun parseParts(v: String): List<Int> {
            val cleaned = normalizeVersion(v)
                .substringBefore("-")
                .substringBefore("+")
            if (cleaned.isBlank()) return emptyList()
            return cleaned.split(".").mapNotNull { it.trim().toIntOrNull() }
        }

        val rParts = parseParts(remote)
        val cParts = parseParts(current)
        if (rParts.isEmpty() || cParts.isEmpty()) {
            return normalizeVersion(remote) != normalizeVersion(current) &&
                normalizeVersion(remote).isNotBlank()
        }

        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun getUpdatesDirectory(context: Context): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.cacheDir, "updates")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getUpdateApkFile(context: Context, fileName: String = UPDATE_APK_FILE_NAME): File {
        return File(getUpdatesDirectory(context), fileName)
    }

    fun markDownloadedUpdateVersion(context: Context, normalizedVersion: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DOWNLOADED_VERSION, normalizeVersion(normalizedVersion))
            .apply()
    }

    fun clearDownloadedUpdateRecord(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_DOWNLOADED_VERSION)
            .apply()
    }

    /**
     * Returns the already-downloaded APK file if it matches [normalizedVersion] and is non-empty.
     */
    fun getDownloadedApkForVersion(context: Context, normalizedVersion: String): File? {
        val cleanTarget = normalizeVersion(normalizedVersion)
        if (cleanTarget.isBlank()) return null
        val savedVersion = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DOWNLOADED_VERSION, null)
        if (savedVersion != cleanTarget) return null
        val apkFile = getUpdateApkFile(context)
        return apkFile.takeIf { it.exists() && it.length() > 0L }
    }

    /**
     * Downloads the APK file to `getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)/Rabbit-AI-update.apk`,
     * deleting any old APK file first, while reporting real-time progress (`0f..1f`).
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        targetFileName: String = UPDATE_APK_FILE_NAME,
        releaseVersion: String? = null,
        onProgress: (progress: Float, downloadedMb: Float, totalMb: Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val destFile = getUpdateApkFile(context, targetFileName)
        if (destFile.exists()) {
            destFile.delete()
        }
        clearDownloadedUpdateRecord(context)

        var currentUrl = downloadUrl.trim()
        var connection: HttpURLConnection? = null
        var redirectCount = 0

        try {
            while (true) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 12_000
                    readTimeout = 25_000
                    setRequestProperty("User-Agent", "RabbitAI-Updater/${installedVersionName()}")
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                }
                val code = conn.responseCode
                if (code in 301..308 && redirectCount < 5) {
                    val location = conn.getHeaderField("Location")
                    if (!location.isNullOrBlank()) {
                        currentUrl = if (location.startsWith("http", ignoreCase = true)) {
                            location
                        } else {
                            URL(URL(currentUrl), location).toString()
                        }
                        conn.disconnect()
                        redirectCount++
                        continue
                    }
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IllegalStateException("Download failed with HTTP $code.")
                }
                connection = conn
                break
            }

            val rawContentLength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connection.contentLengthLong
            } else {
                connection.contentLength.toLong()
            }
            val hasExactLength = rawContentLength > 0L
            val totalBytes = if (hasExactLength) rawContentLength else (48L * 1024 * 1024)
            val totalMb = totalBytes / (1024f * 1024f)

            connection.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L
                    var lastEmitTimeMs = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastEmitTimeMs >= 60L) {
                            lastEmitTimeMs = now
                            val progress = if (hasExactLength) {
                                (totalRead.toFloat() / totalBytes).coerceIn(0f, 0.99f)
                            } else {
                                (totalRead.toFloat() / (totalRead + 2L * 1024 * 1024)).coerceIn(0f, 0.95f)
                            }
                            val downloadedMb = totalRead / (1024f * 1024f)
                            onProgress(progress, downloadedMb, maxOf(totalMb, downloadedMb))
                        }
                    }
                    output.flush()
                    val finalMb = totalRead / (1024f * 1024f)
                    onProgress(1f, finalMb, maxOf(totalMb, finalMb))
                }
            }

            if (!releaseVersion.isNullOrBlank()) {
                markDownloadedUpdateVersion(context, releaseVersion)
            }
            destFile
        } catch (e: Exception) {
            if (destFile.exists()) {
                destFile.delete()
            }
            clearDownloadedUpdateRecord(context)
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Checks whether the app is allowed to request APK installations (Android 8.0+ / API 26+).
     */
    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    /**
     * Intent to open Android's per-app "Install unknown apps" permission settings screen.
     */
    fun createUnknownAppSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Guides the user to grant "Install unknown apps" if needed (API 26+), otherwise launches the
     * system package installer via [FileProvider].
     */
    fun installApk(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            Log.e(TAG, "APK file missing or empty: ${apkFile.absolutePath}")
            return InstallLaunchResult.FAILED
        }

        // On Android 8.0+ (API 26+), check install unknown apps permission first
        if (!canInstallPackages(context)) {
            AppBackgroundResetGuard.suppressNextReset(60_000L)
            return try {
                context.startActivity(createUnknownAppSourcesIntent(context))
                InstallLaunchResult.NEEDS_PERMISSION
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No settings activity for unknown app sources", e)
                InstallLaunchResult.FAILED
            } catch (e: Exception) {
                Log.w(TAG, "Unable to open unknown app sources settings", e)
                InstallLaunchResult.FAILED
            }
        }

        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Grant explicit URI read permission to matching installer activities for OEM compatibility
            val resolved = context.packageManager.queryIntentActivities(
                installIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            for (info in resolved) {
                context.grantUriPermission(
                    info.activityInfo.packageName,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            AppBackgroundResetGuard.suppressNextReset(60_000L)
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No application found to handle package install", e)
            InstallLaunchResult.FAILED
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start install intent", e)
            InstallLaunchResult.FAILED
        }
    }

    /**
     * Helper to create a preview/simulated release for testing the OTA UI and installer without network calls.
     */
    fun createSimulatedRelease(
        tagName: String = "v3.1.0",
        title: String = "ZynxOS 3.1.0 Liquid Core",
        changelog: String = "• Real GitHub Releases Auto-Updater\n• Enhanced Gemini Multimodal Assistant\n• Frosted Glass UI & Speed Improvements"
    ): GitHubReleaseInfo {
        val cleanTag = normalizeVersion(tagName)
        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = changelog,
            apkDownloadUrl = "https://github.com/$GITHUB_REPO/releases/download/$tagName/Rabbit-AI-v$cleanTag.apk",
            apkFileName = "Rabbit-AI-v$cleanTag.apk",
            apkSizeMb = 48.5f,
            publishedAt = "2026-12-18",
            isNewer = isNewerVersion(cleanTag, installedVersionName()),
            normalizedVersion = cleanTag
        )
    }
}
