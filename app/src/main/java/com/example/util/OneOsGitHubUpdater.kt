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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

import android.app.PendingIntent
import android.content.pm.PackageInstaller
import java.security.SecureRandom

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeMb: Float,
    val publishedAt: String,
    val isNewer: Boolean,
    val normalizedVersion: String = OneOsGitHubUpdater.normalizeVersion(tagName),
    val htmlUrl: String? = null,
    val versionCode: Int = 0,
    val rolloutPercent: Int = 100
) {
    /**
     * Unique key per published build so repeated pushes sharing the locked `"ZynxOS 3.1.1"`
     * versionName still notify and download separately when `versionCode` increases.
     */
    val updateKey: String
        get() = if (versionCode > 0) "${normalizedVersion}_b$versionCode" else normalizedVersion

    fun isEligibleForBucket(userBucket: Int): Boolean {
        return rolloutPercent >= 100 || (rolloutPercent > 0 && userBucket in 1..rolloutPercent)
    }
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

/**
 * Production in-app live auto-updater connected to GitHub (`mahmoud-hooda-dev/Rabbit-AI`):
 * - Assigns a permanent random `userBucket` (1..100) per device on first launch
 * - Fetches `version.json` from the dedicated `updates` branch (with Releases API fallback)
 * - Gates automatic updates by `latestVersionCode > BuildConfig.VERSION_CODE` AND `userBucket <= rolloutPercent`
 * - Downloads `.apk` releases with live progress and installs via Android's 1-tap `PackageInstaller` session API
 */
object OneOsGitHubUpdater {
    const val GITHUB_REPO = "mahmoud-hooda-dev/Rabbit-AI"
    const val UPDATES_BRANCH = "updates"
    const val VERSION_MANIFEST_PATH = "version.json"
    const val UPDATE_APK_FILE_NAME = "Rabbit-AI-update.apk"

    val CURRENT_VERSION: String
        get() = installedVersionName()

    private const val TAG = "OneOsGitHubUpdater"
    private const val PREFS_NAME = "oneos_updater_prefs"
    private const val KEY_CUSTOM_REPO = "custom_github_repo"
    private const val KEY_USER_BUCKET = "rollout_user_bucket"
    private const val KEY_DOWNLOADED_VERSION = "downloaded_update_version"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_update_version"
    private const val KEY_LAST_CHECK_TIME_MS = "last_update_check_time_ms"
    private const val LEGACY_PLACEHOLDER_REPO = "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"

    fun installedVersionName(): String {
        return BuildConfig.VERSION_NAME.trim().ifBlank { "ZynxOS 3.1.1" }
    }

    fun installedVersionCode(): Int {
        return BuildConfig.VERSION_CODE
    }

    /**
     * Formats a version label for UI display without prepending a stray `"v"` before named OS
     * versions such as `"ZynxOS 3.1.1"`.
     */
    fun formatDisplayVersion(raw: String): String {
        val clean = raw.trim().ifBlank { installedVersionName() }
        return if (clean.firstOrNull()?.isDigit() == true) "v$clean" else clean
    }

    /**
     * Returns this device's permanent random rollout bucket (`1..100`), creating and persisting
     * it exactly once on first launch.
     */
    fun getOrCreateUserBucket(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getInt(KEY_USER_BUCKET, -1)
        if (existing in 1..100) return existing
        val generated = SecureRandom().nextInt(100) + 1
        prefs.edit().putInt(KEY_USER_BUCKET, generated).apply()
        return generated
    }

    fun hasNotifiedVersion(context: Context, normalizedVersion: String): Boolean {
        val clean = normalizeVersion(normalizedVersion)
        if (clean.isBlank()) return false
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_NOTIFIED_VERSION, null)
        return saved == clean
    }

    fun markNotifiedVersion(context: Context, normalizedVersion: String) {
        val clean = normalizeVersion(normalizedVersion)
        if (clean.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_NOTIFIED_VERSION, clean)
            .apply()
    }

    fun getLastCheckTimeMs(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK_TIME_MS, 0L)
    }

    fun markCheckCompletedNow(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CHECK_TIME_MS, System.currentTimeMillis())
            .apply()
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

    internal fun extractBuildCodeFromTag(tag: String): Int {
        val match = Regex("""(?:^|[-+_])b(\d+)\b|\+(\d+)\b""", RegexOption.IGNORE_CASE).find(tag.trim())
        val codeStr = match?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }
        return codeStr?.toIntOrNull() ?: 0
    }

    /**
     * Pure parser for a single GitHub release JSON object.
     * Extracts `tag_name`, `body`, `html_url`, and prefers a release `.apk` asset.
     */
    internal fun parseReleaseJson(
        jsonStr: String,
        currentVersion: String = installedVersionName(),
        currentVersionCode: Int = installedVersionCode()
    ): GitHubReleaseInfo {
        return parseReleaseObject(JSONObject(jsonStr), currentVersion, currentVersionCode)
    }

    /**
     * Pure parser for the GitHub `/releases` JSON array endpoint (fallback when `/releases/latest` is 404).
     * Picks the first non-draft release that has an attached `.apk` asset, or the first non-draft release.
     */
    internal fun parseReleasesListJson(
        jsonStr: String,
        currentVersion: String = installedVersionName(),
        currentVersionCode: Int = installedVersionCode()
    ): GitHubReleaseInfo? {
        val array = JSONArray(jsonStr)
        var firstNonDraft: GitHubReleaseInfo? = null
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) continue
            val parsed = parseReleaseObject(obj, currentVersion, currentVersionCode)
            if (firstNonDraft == null) firstNonDraft = parsed
            if (!parsed.apkDownloadUrl.isNullOrBlank()) return parsed
        }
        return firstNonDraft
    }

    private fun parseReleaseObject(
        root: JSONObject,
        currentVersion: String,
        currentVersionCode: Int = installedVersionCode()
    ): GitHubReleaseInfo {
        val tagName = root.optString("tag_name", "").trim()
        val normalized = normalizeVersion(tagName)
        val rawTitle = if (root.isNull("name")) "" else root.optString("name", "").trim()
        val title = rawTitle.ifBlank { if (normalized.isNotBlank()) "Rabbit AI · ${formatDisplayVersion(normalized)}" else "New Update" }
        val rawBody = if (root.isNull("body")) "" else root.optString("body", "").trim()
        val body = rawBody.ifBlank { "Performance improvements, bug fixes, and latest Rabbit AI upgrades." }
        val publishedAt = if (root.isNull("published_at")) "" else root.optString("published_at", "").trim()
        val htmlUrl = if (root.isNull("html_url")) null else root.optString("html_url", "").trim().takeIf { it.isNotBlank() }

        var downloadUrl: String? = null
        var fileName: String? = null
        var sizeBytes = 0L
        var fallbackUrl: String? = null
        var fallbackName: String? = null
        var fallbackSize = 0L
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val url = asset.optString("browser_download_url", "").trim()
                    if (url.isNotBlank()) {
                        val size = asset.optLong("size", 0L)
                        if (fallbackUrl == null) {
                            fallbackUrl = url
                            fallbackName = name
                            fallbackSize = size
                        }
                        if (name.contains("release", ignoreCase = true) ||
                            !name.contains("debug", ignoreCase = true)
                        ) {
                            downloadUrl = url
                            fileName = name
                            sizeBytes = size
                            break
                        }
                    }
                }
            }
        }
        if (downloadUrl == null) {
            downloadUrl = fallbackUrl
            fileName = fallbackName
            sizeBytes = fallbackSize
        }

        val remoteBuildCode = extractBuildCodeFromTag(tagName)
        val isNewer = when {
            remoteBuildCode > 0 && currentVersionCode > 0 -> remoteBuildCode > currentVersionCode
            normalized.isNotBlank() && isNewerVersion(normalized, currentVersion) -> {
                // Only treat a tag without an explicit build code as newer when its semver is strictly higher
                // than the installed OS version (prevents legacy tags like v1.0.17 from beating ZynxOS 3.1.1 / build 101+).
                true
            }
            else -> false
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = body,
            apkDownloadUrl = downloadUrl,
            apkFileName = fileName,
            apkSizeMb = if (sizeBytes > 0L) sizeBytes / (1024f * 1024f) else 0f,
            publishedAt = publishedAt,
            isNewer = isNewer,
            normalizedVersion = normalized,
            htmlUrl = htmlUrl,
            versionCode = remoteBuildCode
        )
    }

    /**
     * Pure parser for `version.json` served from the dedicated `updates` branch.
     * Supports: `latestVersionCode`, `versionName`, `rolloutPercent`, `apkUrl`, `releaseNotes`.
     */
    internal fun parseVersionManifestJson(
        jsonStr: String,
        currentVersionCode: Int = installedVersionCode(),
        currentVersionName: String = installedVersionName()
    ): GitHubReleaseInfo {
        val root = JSONObject(jsonStr)
        val latestCode = root.optInt("latestVersionCode", 0)
        val rawVersionName = root.optString("versionName", "").trim()
        val normalized = normalizeVersion(rawVersionName).ifBlank { currentVersionName }
        val tagName = if (normalized.firstOrNull()?.isDigit() == true) "v$normalized" else normalized
        val rolloutPercent = root.optInt("rolloutPercent", 100).coerceIn(0, 100)
        val apkUrl = root.optString("apkUrl", "").trim().takeIf { it.isNotBlank() }
        val apkFileName = apkUrl?.substringAfterLast('/')?.substringBefore('?')?.takeIf { it.isNotBlank() }
        val releaseNotes = root.optString("releaseNotes", "").trim()
            .ifBlank { "Performance improvements, bug fixes, and latest Rabbit AI upgrades." }
        val title = root.optString("title", "").trim()
            .ifBlank { "Rabbit AI · ${formatDisplayVersion(normalized)}" }
        val apkSizeMb = root.optDouble("apkSizeMb", 0.0).toFloat().coerceAtLeast(0f)

        val isNewer = when {
            latestCode > 0 -> latestCode > currentVersionCode
            normalized.isNotBlank() -> isNewerVersion(normalized, currentVersionName)
            else -> false
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = releaseNotes,
            apkDownloadUrl = apkUrl,
            apkFileName = apkFileName,
            apkSizeMb = apkSizeMb,
            publishedAt = root.optString("publishedAt", "").trim(),
            isNewer = isNewer,
            normalizedVersion = normalized,
            htmlUrl = apkUrl,
            versionCode = latestCode,
            rolloutPercent = rolloutPercent
        )
    }

    private fun httpGetString(
        endpoint: String,
        currentVersion: String,
        acceptHeader: String = "application/vnd.github+json"
    ): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                defaultUseCaches = false
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("Expires", "0")
                if (acceptHeader.contains("github")) {
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
                setRequestProperty("User-Agent", "RabbitAI-Updater/$currentVersion")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                ""
            }
            code to body
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Fetches `version.json` from the dedicated `updates` branch first (supporting gradual rollout
     * gating via `latestVersionCode` and `rolloutPercent`), falling back seamlessly to the GitHub
     * Releases API if `updates/version.json` has not been published yet.
     */
    suspend fun checkLatestRelease(
        repo: String = GITHUB_REPO,
        currentVersion: String = installedVersionName(),
        currentVersionCode: Int = installedVersionCode()
    ): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = repo.trim().trim('/')
            val cacheBust = System.currentTimeMillis()

            // 1. Primary: static version.json on dedicated `updates` branch
            val manifestResult = runCatching {
                val (manifestCode, manifestBody) = httpGetString(
                    endpoint = "https://raw.githubusercontent.com/$cleanRepo/$UPDATES_BRANCH/$VERSION_MANIFEST_PATH?t=$cacheBust",
                    currentVersion = currentVersion,
                    acceptHeader = "application/json"
                )
                if (manifestCode in 200..299 && manifestBody.isNotBlank()) {
                    parseVersionManifestJson(
                        jsonStr = manifestBody,
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersion
                    )
                } else {
                    null
                }
            }.getOrNull()
            if (manifestResult != null) {
                return@runCatching manifestResult
            }

            // 2. Fallback: GitHub Releases API (before first CI run populates `updates` branch)
            val (latestCode, latestBody) = httpGetString(
                "https://api.github.com/repos/$cleanRepo/releases/latest?t=$cacheBust",
                currentVersion
            )
            when {
                latestCode in 200..299 && latestBody.isNotBlank() -> {
                    parseReleaseJson(
                        jsonStr = latestBody,
                        currentVersion = currentVersion,
                        currentVersionCode = currentVersionCode
                    )
                }
                latestCode == 404 -> {
                    val (listCode, listBody) = httpGetString(
                        "https://api.github.com/repos/$cleanRepo/releases?per_page=10&t=$cacheBust",
                        currentVersion
                    )
                    if (listCode in 200..299 && listBody.isNotBlank()) {
                        parseReleasesListJson(
                            jsonStr = listBody,
                            currentVersion = currentVersion,
                            currentVersionCode = currentVersionCode
                        ) ?: throw IllegalStateException("No published APK releases found for '$cleanRepo'.")
                    } else {
                        throw IllegalStateException("No published releases found for '$cleanRepo' (HTTP 404).")
                    }
                }
                latestCode == 403 -> {
                    throw IllegalStateException("GitHub API rate limit reached (HTTP 403). Try again later.")
                }
                else -> {
                    throw IllegalStateException("Unable to check updates (HTTP $latestCode).")
                }
            }
        }
    }

    /**
     * Compares two numeric semantic version strings (including named OS labels such as
     * `"ZynxOS 3.1.1"` vs `"v1.0.17"`). Returns `true` strictly when [remote] is newer than [current].
     */
    fun isNewerVersion(remote: String, current: String): Boolean {
        fun parseParts(v: String): List<Int> {
            val cleaned = normalizeVersion(v)
                .substringBefore("-")
                .substringBefore("+")
            val match = Regex("""(\d+(?:\.\d+)*)""").find(cleaned) ?: return emptyList()
            return match.value.split(".").mapNotNull { it.toIntOrNull() }
        }

        val rParts = parseParts(remote)
        val cParts = parseParts(current)
        if (rParts.isEmpty() || cParts.isEmpty()) {
            return false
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
     * Installs the downloaded APK using Android's 1-tap [PackageInstaller] session API on IO thread,
     * falling back to Unknown App Sources settings if `REQUEST_INSTALL_PACKAGES` is not yet granted.
     */
    suspend fun installApkViaPackageInstaller(
        context: Context,
        apkFile: File
    ): InstallLaunchResult = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            Log.e(TAG, "APK file missing or empty: ${apkFile.absolutePath}")
            UpdateInstallReceiver.setFailed(
                messageEn = "Downloaded APK file is missing or empty.",
                messageAr = "ملف التحديث مفقود أو فارغ."
            )
            return@withContext InstallLaunchResult.FAILED
        }

        if (!canInstallPackages(context)) {
            AppBackgroundResetGuard.suppressNextReset(60_000L)
            return@withContext try {
                context.startActivity(createUnknownAppSourcesIntent(context))
                InstallLaunchResult.NEEDS_PERMISSION
            } catch (e: Exception) {
                Log.w(TAG, "Unable to open unknown app sources settings", e)
                InstallLaunchResult.FAILED
            }
        }

        UpdateInstallReceiver.setInstalling()
        val packageInstaller = context.packageManager.packageInstaller
        var sessionId = -1
        var session: PackageInstaller.Session? = null
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setInstallReason(PackageManager.INSTALL_REASON_USER)
                }
            }
            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            apkFile.inputStream().use { input ->
                session.openWrite("rabbit_ai_update.apk", 0L, apkFile.length()).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    session.fsync(output)
                }
            }

            val statusIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                action = UpdateInstallReceiver.ACTION_INSTALL_STATUS
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val pendingIntent = PendingIntent.getBroadcast(context, sessionId, statusIntent, flags)
            AppBackgroundResetGuard.suppressNextReset(60_000L)
            session.commit(pendingIntent.intentSender)
            InstallLaunchResult.LAUNCHED
        } catch (e: Exception) {
            Log.e(TAG, "PackageInstaller commit failed; falling back to ACTION_VIEW", e)
            runCatching { session?.abandon() }
            if (sessionId != -1) {
                runCatching { packageInstaller.abandonSession(sessionId) }
            }
            val fallbackResult = installApk(context, apkFile)
            if (fallbackResult == InstallLaunchResult.FAILED) {
                UpdateInstallReceiver.setFailed(
                    messageEn = "Unable to launch the Android package installer: ${e.localizedMessage ?: "error"}",
                    messageAr = "تعذر تشغيل مثبت النظام لهذا الملف."
                )
            } else {
                UpdateInstallReceiver.reset()
            }
            fallbackResult
        } finally {
            runCatching { session?.close() }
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
        tagName: String = "ZynxOS 3.1.1",
        title: String = "Rabbit AI · ZynxOS 3.1.1",
        changelog: String = "• Real GitHub Releases Auto-Updater\n• Enhanced Rabbit AI Multimodal Assistant\n• Frosted Glass UI & Speed Improvements"
    ): GitHubReleaseInfo {
        val cleanTag = normalizeVersion(tagName)
        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            changelog = changelog,
            apkDownloadUrl = "https://github.com/$GITHUB_REPO/releases/download/v3.1.1-b1/Rabbit-AI-release.apk",
            apkFileName = "Rabbit-AI-release.apk",
            apkSizeMb = 48.5f,
            publishedAt = "2027-01-01",
            isNewer = isNewerVersion(cleanTag, installedVersionName()),
            normalizedVersion = cleanTag
        )
    }
}
