package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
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
 * Connects to GitHub Releases API (with cache-busting), compares version against CURRENT_VERSION,
 * downloads the real .apk package with live progress, and triggers Android's package installer.
 */
object OneOsGitHubUpdater {
    // Configurable GitHub Repository constant as requested
    const val GITHUB_REPO = "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"
    const val CURRENT_VERSION = "3.0.0"

    suspend fun checkLatestRelease(repo: String = GITHUB_REPO): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = "https://api.github.com/repos/$repo/releases/latest?t=${System.currentTimeMillis()}"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", "RabbitAI-OneOS-Updater/$CURRENT_VERSION")
            }
            if (conn.responseCode in 200..299) {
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
            } else {
                null
            }
        }
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.filter { c -> c.isDigit() }.toIntOrNull() }
        val cParts = current.split(".").mapNotNull { it.filter { c -> c.isDigit() }.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        targetFileName: String = "rabbit_ai_update.apk",
        onProgress: (progress: Float, downloadedMb: Float, totalMb: Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
        if (!storageDir.exists()) storageDir.mkdirs()
        val destFile = File(storageDir, targetFileName)

        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "RabbitAI-OneOS-Updater")
        }
        val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: (48L * 1024 * 1024)
        val totalMb = totalBytes / (1024f * 1024f)

        conn.inputStream.use { input ->
            FileOutputStream(destFile).use { output ->
                val buffer = ByteArray(8 * 1024)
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
        destFile
    }

    fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }
}
