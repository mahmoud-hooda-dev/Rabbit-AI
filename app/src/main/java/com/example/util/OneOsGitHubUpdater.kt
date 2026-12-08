package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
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
    val isNewer: Boolean
)

/**
 * Real OTA APK updater modeled after OneOS on GitHub.
 * Connects to GitHub Releases API (with cache-busting), compares version against CURRENT_VERSION ("3.0.0"),
 * downloads the real .apk package with live progress, and triggers Android's Package Installer.
 */
object OneOsGitHubUpdater {
    // Configurable GitHub Repository constant as requested
    const val GITHUB_REPO = "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"
    const val CURRENT_VERSION = "3.0.0"

    private const val PREFS_NAME = "oneos_updater_prefs"
    private const val KEY_CUSTOM_REPO = "custom_github_repo"

    /**
     * Resolves the configured GitHub repository (e.g. "mahmouddodda/rabbit-ai" or fallback GITHUB_REPO).
     */
    fun getEffectiveRepo(context: Context? = null): String {
        if (context != null) {
            val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CUSTOM_REPO, null)?.trim()
            if (!saved.isNullOrBlank() && saved.contains("/")) {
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
        if (repo.isNullOrBlank()) {
            prefs.edit().remove(KEY_CUSTOM_REPO).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_REPO, repo.trim()).apply()
        }
    }

    /**
     * Fetches the latest release from the specified GitHub repository and compares tag_name to [CURRENT_VERSION].
     */
    suspend fun checkLatestRelease(repo: String = GITHUB_REPO): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = repo.trim()
            val endpoint = "https://api.github.com/repos/$cleanRepo/releases/latest?t=${System.currentTimeMillis()}"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", "RabbitAI-OneOS-Updater/$CURRENT_VERSION")
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonStr)
                val tagName = root.optString("tag_name", "").trim()
                val title = root.optString("name", "New Update").trim().ifBlank { tagName }
                val body = root.optString("body", "ZynxOS 4 liquid-glass shell and frontier AI optimizations.").trim()
                val publishedAt = root.optString("published_at", "")

                var downloadUrl: String? = null
                var fileName: String? = null
                var sizeBytes = 0L
                val assets = root.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            downloadUrl = asset.optString("browser_download_url")
                            fileName = name
                            sizeBytes = asset.optLong("size", 0L)
                            break
                        }
                    }
                    if (downloadUrl == null && assets.length() > 0) {
                        val first = assets.getJSONObject(0)
                        downloadUrl = first.optString("browser_download_url")
                        fileName = first.optString("name", "rabbit-ai-update.apk")
                        sizeBytes = first.optLong("size", 0L)
                    }
                }

                val cleanTag = tagName.removePrefix("v").removePrefix("V").trim()
                val isNewer = isNewerVersion(cleanTag, CURRENT_VERSION)

                GitHubReleaseInfo(
                    tagName = tagName,
                    title = title,
                    changelog = body,
                    apkDownloadUrl = downloadUrl,
                    apkFileName = fileName,
                    apkSizeMb = if (sizeBytes > 0) sizeBytes / (1024f * 1024f) else 48.5f,
                    publishedAt = publishedAt,
                    isNewer = isNewer
                )
            } else if (responseCode == 404) {
                // Repository or releases not found
                throw IllegalStateException("GitHub repository '$cleanRepo' releases not found (HTTP 404).")
            } else if (responseCode == 403) {
                throw IllegalStateException("GitHub API rate limit exceeded (HTTP 403).")
            } else {
                throw IllegalStateException("GitHub API returned HTTP $responseCode")
            }
        }
    }

    /**
     * Accurately compares two semantic version strings (e.g., "3.1.0" or "v4.0.0" against "3.0.0").
     * Returns true if remote is strictly newer than current.
     */
    fun isNewerVersion(remote: String, current: String): Boolean {
        fun parseParts(v: String): List<Int> {
            val cleaned = v.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+")
            return cleaned.split(".").mapNotNull { it.trim().toIntOrNull() }
        }

        val rParts = parseParts(remote)
        val cParts = parseParts(current)
        if (rParts.isEmpty() || cParts.isEmpty()) {
            return remote.trim() != current.trim()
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

    /**
     * Downloads the APK file to app cache/downloads with live progress and automatic redirect handling (e.g. AWS S3).
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        targetFileName: String = "rabbit_ai_update.apk",
        onProgress: (progress: Float, downloadedMb: Float, totalMb: Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.cacheDir
        if (!storageDir.exists()) storageDir.mkdirs()
        val destFile = File(storageDir, targetFileName)

        var currentUrl = downloadUrl
        var connection: HttpURLConnection? = null
        var redirectCount = 0

        while (true) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 12_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "RabbitAI-OneOS-Updater/$CURRENT_VERSION")
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
            }
            val code = conn.responseCode
            if (code in 301..308 && redirectCount < 5) {
                val location = conn.getHeaderField("Location")
                if (!location.isNullOrBlank()) {
                    currentUrl = if (location.startsWith("http")) location else URL(URL(currentUrl), location).toString()
                    conn.disconnect()
                    redirectCount++
                    continue
                }
            }
            connection = conn
            break
        }

        val totalBytes = connection!!.contentLengthLong.takeIf { it > 0 } ?: (48L * 1024 * 1024)
        val totalMb = totalBytes / (1024f * 1024f)

        connection.inputStream.use { input ->
            FileOutputStream(destFile).use { output ->
                val buffer = ByteArray(16 * 1024)
                var bytesRead: Int
                var totalRead = 0L
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    val progress = (totalRead.toFloat() / totalBytes).coerceIn(0f, 1f)
                    val downloadedMb = totalRead / (1024f * 1024f)
                    onProgress(progress, downloadedMb, totalMb)
                }
                output.flush()
            }
        }

        // Ensure readable permission flags
        destFile.setReadable(true, false)
        destFile
    }

    /**
     * Triggers the Android Package Installer for the downloaded APK file via FileProvider.
     * Compatible with Android 8.0 (API 26) through Android 17 (API 36+).
     */
    fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        // On Android 8.0+ (API 26+), check if unknown sources permission is granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val manageSourcesIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(manageSourcesIntent)
                } catch (e: ActivityNotFoundException) {
                    Log.w("OneOsGitHubUpdater", "No settings activity for unknown app sources", e)
                } catch (e: Exception) {
                    Log.w("OneOsGitHubUpdater", "Unable to open unknown app sources settings", e)
                }
            }
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        // Grant URI read permission to all matching activities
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

        try {
            context.startActivity(installIntent)
        } catch (e: ActivityNotFoundException) {
            Log.e("OneOsGitHubUpdater", "No application found to handle package install", e)
        } catch (e: Exception) {
            Log.e("OneOsGitHubUpdater", "Failed to start install intent", e)
        }
    }

    /**
     * Helper to create a preview/simulated release for testing the OTA UI and installer without network calls.
     */
    fun createSimulatedRelease(
        tagName: String = "v3.1.0",
        title: String = "ZynxOS 3.1.0 Liquid Core",
        changelog: String = "• Real OneOS GitHub OTA Pipeline\n• Enhanced Gemini 4 Multimodal Assistant\n• ColorOS 17 Liquid Glass Fluidity"
    ): GitHubReleaseInfo {
        val cleanTag = tagName.removePrefix("v").removePrefix("V").trim()
        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = changelog,
            apkDownloadUrl = "https://github.com/rabbit-mobility/rabbit-ai/releases/download/$tagName/RabbitAI-v$cleanTag-release.apk",
            apkFileName = "RabbitAI-v$cleanTag-release.apk",
            apkSizeMb = 48.5f,
            publishedAt = "2026-12-02",
            isNewer = isNewerVersion(cleanTag, CURRENT_VERSION)
        )
    }
}
