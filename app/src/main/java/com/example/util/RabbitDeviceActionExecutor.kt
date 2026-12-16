package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.Locale

data class InAppMapCommand(
    val nonce: Long = System.currentTimeMillis(),
    val targetStyleCode: String? = null,
    val searchPlace: String? = null,
    val routeFrom: String? = null,
    val routeTo: String? = null
)

data class DeviceActionResult(
    val handled: Boolean,
    val succeeded: Boolean,
    val messageEn: String,
    val messageAr: String,
    val actionBadge: String = "",
    val launchedPackage: String? = null,
    val steps: List<DeviceActionResult> = emptyList(),
    internal val launchIntent: Intent? = null,
    val inAppMapCommand: InAppMapCommand? = null
) {
    fun localizedMessage(isArabic: Boolean): String = if (isArabic) messageAr else messageEn
}

data class GeminiActionParseResult(
    val cleanedText: String,
    val executedActions: List<DeviceActionResult>,
    val inAppMapCommand: InAppMapCommand? = null
)

/**
 * Executes real Android device & app actions + Multi-Tasking Workflows for Rabbit AI:
 * - Multi-step chained workflows (e.g. "Open camera take a pic and then open whatsapp and search Ahmed")
 * - Launch WhatsApp or ANY installed launcher app (with bilingual EN/AR aliases + PackageManager fuzzy match)
 * - Search WhatsApp contacts/queries + send WhatsApp messages via wa.me / ACTION_SEND
 * - Camera launch & photo capture mode
 * - Play / Search on YouTube, Navigate on Google Maps, Set Timers & Alarms, Flashlight, Dialer, Web Search, Clipboard
 */
object RabbitDeviceActionExecutor {

    private const val TAG = "RabbitDeviceActions"

    private data class KnownAppAlias(
        val canonicalName: String,
        val aliases: List<String>,
        val packageIds: List<String>
    )

    private val KNOWN_APPS = listOf(
        KnownAppAlias(
            canonicalName = "WhatsApp",
            aliases = listOf("whatsapp", "whats app", "watsapp", "whtsapp", "wa", "واتساب", "واتس اب", "واتس", "الواتساب", "الواتس"),
            packageIds = listOf("com.whatsapp", "com.whatsapp.w4b")
        ),
        KnownAppAlias(
            canonicalName = "Instagram",
            aliases = listOf("instagram", "insta", "ig", "انستجرام", "انستغرام", "انستا", "الانستا"),
            packageIds = listOf("com.instagram.android")
        ),
        KnownAppAlias(
            canonicalName = "YouTube",
            aliases = listOf("youtube", "you tube", "yt", "يوتيوب", "اليوتيوب"),
            packageIds = listOf("com.google.android.youtube")
        ),
        KnownAppAlias(
            canonicalName = "TikTok",
            aliases = listOf("tiktok", "tik tok", "تيك توك", "تيكتوك"),
            packageIds = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        ),
        KnownAppAlias(
            canonicalName = "Facebook",
            aliases = listOf("facebook", "fb", "فيسبوك", "فيس بوك", "الفيس", "فيس"),
            packageIds = listOf("com.facebook.katana", "com.facebook.lite")
        ),
        KnownAppAlias(
            canonicalName = "Messenger",
            aliases = listOf("messenger", "ماسنجر", "الماسنجر"),
            packageIds = listOf("com.facebook.orca")
        ),
        KnownAppAlias(
            canonicalName = "Telegram",
            aliases = listOf("telegram", "تيليجرام", "تليجرام", "تلغرام"),
            packageIds = listOf("org.telegram.messenger", "org.telegram.plus")
        ),
        KnownAppAlias(
            canonicalName = "Spotify",
            aliases = listOf("spotify", "سبوتيفاي"),
            packageIds = listOf("com.spotify.music")
        ),
        KnownAppAlias(
            canonicalName = "Snapchat",
            aliases = listOf("snapchat", "snap", "سناب شات", "سناب"),
            packageIds = listOf("com.snapchat.android")
        ),
        KnownAppAlias(
            canonicalName = "X",
            aliases = listOf("twitter", "x app", "تويتر", "اكس"),
            packageIds = listOf("com.twitter.android")
        ),
        KnownAppAlias(
            canonicalName = "Chrome",
            aliases = listOf("chrome", "google chrome", "browser", "كروم", "جوجل كروم", "المتصفح"),
            packageIds = listOf("com.android.chrome", "com.sec.android.app.sbrowser")
        ),
        KnownAppAlias(
            canonicalName = "Google Maps",
            aliases = listOf("google maps", "maps", "map", "خرائط جوجل", "خرائط", "الخرائط"),
            packageIds = listOf("com.google.android.apps.maps")
        ),
        KnownAppAlias(
            canonicalName = "Gmail",
            aliases = listOf("gmail", "mail", "email", "جيميل", "البريد", "الايميل"),
            packageIds = listOf("com.google.android.gm")
        ),
        KnownAppAlias(
            canonicalName = "Google Photos",
            aliases = listOf("photos", "gallery", "google photos", "الصور", "المعرض", "الاستوديو"),
            packageIds = listOf("com.google.android.apps.photos", "com.sec.android.gallery3d")
        ),
        KnownAppAlias(
            canonicalName = "Calendar",
            aliases = listOf("calendar", "التقويم"),
            packageIds = listOf("com.google.android.calendar", "com.samsung.android.calendar")
        ),
        KnownAppAlias(
            canonicalName = "Calculator",
            aliases = listOf("calculator", "calc", "الالة الحاسبة", "الآلة الحاسبة", "حاسبة"),
            packageIds = listOf("com.google.android.calculator", "com.sec.android.app.popupcalculator", "com.android.calculator2")
        ),
        KnownAppAlias(
            canonicalName = "Clock",
            aliases = listOf("clock", "alarm", "الساعة", "المنبه"),
            packageIds = listOf("com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock")
        ),
        KnownAppAlias(
            canonicalName = "Play Store",
            aliases = listOf("play store", "google play", "متجر بلاي", "جوجل بلاي", "المتجر"),
            packageIds = listOf("com.android.vending")
        ),
        KnownAppAlias(
            canonicalName = "Uber",
            aliases = listOf("uber", "أوبر", "اوبر"),
            packageIds = listOf("com.ubercab")
        ),
        KnownAppAlias(
            canonicalName = "Careem",
            aliases = listOf("careem", "كريم"),
            packageIds = listOf("com.careem.acma")
        ),
        KnownAppAlias(
            canonicalName = "Talabat",
            aliases = listOf("talabat", "طلبات"),
            packageIds = listOf("com.talabat")
        ),
        KnownAppAlias(
            canonicalName = "Discord",
            aliases = listOf("discord", "ديسكورد"),
            packageIds = listOf("com.discord")
        ),
        KnownAppAlias(
            canonicalName = "Netflix",
            aliases = listOf("netflix", "نتفليكس"),
            packageIds = listOf("com.netflix.mediaclient")
        )
    )

    private val ACTION_TAG_REGEX = Regex("""\[\[ACTION:([A-Z_]+)(?::([^\]]*))?\]\]""")

    private val SEQUENTIAL_SPLIT_REGEX = Regex(
        """\s*(?:,?\s*\band\s+then\b|,?\s*\bafter\s+that\b|,?\s*\bthen\b|,?\s*\bnext\b|\s+ثم\s+|\s+وبعدين\s+|\s+وبعدها\s+|\s+بعدين\s+|\s+بعد\s+كده\s+|\s+بعد\s+ذلك\s+)\s*""",
        RegexOption.IGNORE_CASE
    )

    private val IMPERATIVE_SPLIT_AND_REGEX = Regex(
        """\s+(?:and|و)\s+(?=(?:open|launch|start|run|take|snap|capture|turn|set|search|find|look|call|dial|navigate|send|play|copy|switch|go\s+to|افتح|افتحي|شغل|شغلي|صور|التقط|خد|ابحث|دور|اضبط|اتصل|ابعت|انسخ)\b)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Splits compound user requests into ordered device-action clauses while preserving paired idioms
     * like "open whatsapp and search <query>" or "open camera and take a pic".
     */
    internal fun splitCompoundActionClauses(rawQuery: String): List<String> {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) return emptyList()

        val primarySegments = SEQUENTIAL_SPLIT_REGEX.split(trimmed)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val finalClauses = mutableListOf<String>()
        for (segment in primarySegments) {
            if (isAtomicPairedClause(segment)) {
                finalClauses.add(segment)
            } else {
                val subParts = IMPERATIVE_SPLIT_AND_REGEX.split(segment)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (subParts.size > 1) {
                    finalClauses.addAll(subParts)
                } else {
                    finalClauses.add(segment)
                }
            }
        }
        return finalClauses
    }

    private fun isAtomicPairedClause(segment: String): Boolean {
        val lower = segment.lowercase(Locale.ROOT)
        // "open whatsapp and search Ahmed" / "افتح واتساب وابحث عن محمود"
        if ((lower.contains("whatsapp") || lower.contains("واتساب") || lower.contains("واتس")) &&
            (lower.contains("search") || lower.contains("find") || lower.contains("ابحث") || lower.contains("دور"))
        ) {
            return true
        }
        // "open youtube and search/play ..."
        if ((lower.contains("youtube") || lower.contains("يوتيوب")) &&
            (lower.contains("search") || lower.contains("play") || lower.contains("ابحث") || lower.contains("شغل"))
        ) {
            return true
        }
        // "open camera and take a pic"
        if ((lower.contains("camera") || lower.contains("كاميرا")) &&
            (lower.contains("pic") || lower.contains("photo") || lower.contains("selfie") || lower.contains("صور"))
        ) {
            return true
        }
        return false
    }

    /**
     * Parses direct user voice/text commands (single or multi-step workflows) for instant execution.
     * Returns null when the prompt is conversational/analytical and should go directly to Gemini AI.
     */
    fun tryExecuteQuickCommand(context: Context, rawQuery: String): DeviceActionResult? {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) return null

        val clauses = splitCompoundActionClauses(trimmed)
        if (clauses.size <= 1) {
            val single = resolveQuickCommandAction(context, trimmed, launchImmediately = true)
            return single?.copy(steps = listOf(single))
        }

        // Multi-step execution plan: resolve every clause cleanly before dispatching Intents
        val plannedSteps = mutableListOf<DeviceActionResult>()
        for (clause in clauses) {
            val stepResult = resolveQuickCommandAction(context, clause, launchImmediately = false)
            if (stepResult != null && stepResult.handled) {
                plannedSteps.add(stepResult)
            }
        }

        // If the user only had one real action clause mixed with conversational/unknown text (or none),
        // avoid swallowing complex queries that Gemini should handle with [[ACTION:...]] multi-tags.
        if (plannedSteps.isEmpty()) return null
        if (plannedSteps.size < clauses.size && !plannedSteps.all { it.succeeded }) {
            return null
        }

        return dispatchMultiStepPlan(context, plannedSteps)
    }

    private fun dispatchMultiStepPlan(
        context: Context,
        steps: List<DeviceActionResult>
    ): DeviceActionResult {
        if (steps.size == 1) {
            val only = steps.first()
            only.launchIntent?.let { intent ->
                val ok = startSafe(context, intent)
                val updated = only.copy(succeeded = only.succeeded && ok)
                return updated.copy(steps = listOf(updated))
            }
            return only.copy(steps = listOf(only))
        }

        val intentsToStack = steps.mapNotNull { it.launchIntent }
        if (intentsToStack.isNotEmpty()) {
            // Android startActivities places the LAST intent on top of the task stack.
            // Reversing means Step 1 (e.g., Camera) opens immediately in front of the user,
            // and pressing Back reveals Step 2 (e.g., WhatsApp) already open beneath it!
            val orderedStack = intentsToStack.reversed().toTypedArray()
            val stackedOk = try {
                ContextCompat.startActivities(context, orderedStack, null)
                true
            } catch (e: Exception) {
                Log.w(TAG, "startActivities fallback to sequential start: ${e.message}")
                var anyOk = false
                intentsToStack.forEach { intent ->
                    if (startSafe(context, intent)) anyOk = true
                }
                anyOk
            }
            Log.d(TAG, "Dispatched ${intentsToStack.size} stacked intents (ok=$stackedOk)")
        }

        val stepSummaryEn = steps.mapIndexed { idx, res ->
            "${idx + 1}. ${res.messageEn}"
        }.joinToString("\n")
        val stepSummaryAr = steps.mapIndexed { idx, res ->
            "${idx + 1}. ${res.messageAr}"
        }.joinToString("\n")
        val combinedBadge = "Multi-Task (${steps.size}): " +
            steps.mapNotNull { it.actionBadge.takeIf { b -> b.isNotBlank() } }.joinToString(" → ")

        return DeviceActionResult(
            handled = true,
            succeeded = steps.any { it.succeeded },
            messageEn = "Multi-step workflow launched:\n$stepSummaryEn",
            messageAr = "تم تنفيذ سلسلة المهام بنجاح:\n$stepSummaryAr",
            actionBadge = combinedBadge,
            launchedPackage = steps.firstOrNull { it.launchedPackage != null }?.launchedPackage,
            steps = steps
        )
    }

    private fun resolveQuickCommandAction(
        context: Context,
        rawClause: String,
        launchImmediately: Boolean
    ): DeviceActionResult? {
        val trimmed = rawClause.trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase(Locale.ROOT)

        // 0. Multi-Word Camera & Photo Capture ("open camera take a pic", "take a photo", "صور صورة")
        if (Regex(
                """^(?:please\s+|can\s+you\s+)?(?:(?:open\s+(?:the\s+)?camera\s*(?:and\s*)?)?(?:take|snap|capture)\s+(?:a\s+)?(?:pic|picture|photo|selfie)|(?:افتح\s+الكاميرا\s*(?:و)?\s*)?(?:صور|التقط|خد)\s+صورة)\b""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(trimmed) ||
            lower == "open camera" || lower == "افتح الكاميرا" || lower == "كاميرا"
        ) {
            return openCamera(context, isPhotoCapture = true, launchNow = launchImmediately)
        }

        // 1. WhatsApp Search ("open whatsapp and search Ahmed", "search whatsapp for Omar", "ابحث في واتساب عن محمود")
        val waSearchMatch = Regex(
            """^(?:(?:open|launch|start)\s+(?:whatsapp|wa)\s+and\s+(?:search|find|look\s+for)\s+(?:for\s+)?|search\s+(?:on\s+|in\s+)?whatsapp\s+(?:for\s+)?|whatsapp\s+search\s+(?:for\s+)?|search\s+(.+?)\s+(?:on|in)\s+whatsapp|(?:افتح|شغل)\s+(?:واتساب|الواتساب|واتس)\s+و?(?:ابحث|دور)\s+(?:عن|على)\s+|(?:ابحث|دور)\s+(?:في|على)\s+(?:واتساب|الواتساب|واتس)\s+(?:عن|على)\s+)(.*)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (waSearchMatch != null) {
            val searchTarget = (waSearchMatch.groupValues[1].ifBlank { waSearchMatch.groupValues[2] }).trim()
            if (searchTarget.isNotBlank()) {
                return searchInWhatsApp(context, searchTarget, launchNow = launchImmediately)
            }
        }

        // 2. Flashlight ON / OFF
        if (lower.contains("flashlight") || lower.contains("torch") || lower.contains("كشاف") || lower.contains("فلاش")) {
            val turnOff = lower.contains("off") || lower.contains("disable") || lower.contains("اقفل") || lower.contains("اطفي") || lower.contains("إطفاء") || lower.contains("ايقاف")
            val turnOn = lower.contains("on") || lower.contains("enable") || lower.contains("شغل") || lower.contains("افتح")
            if (turnOn || turnOff) {
                return setFlashlight(context, enable = !turnOff)
            }
        }

        // 3. Timer / Countdown
        val timerMatch = Regex(
            """(?:set\s+(?:a\s+)?timer\s+(?:for\s+)?|timer\s+(?:for\s+)?|اضبط\s+مؤقت\s+|مؤقت\s+)(\d+)\s*(second|seconds|sec|secs|minute|minutes|min|mins|hour|hours|hr|hrs|ثانية|ثواني|دقيقة|دقائق|ساعة|ساعات)""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (timerMatch != null) {
            val amount = timerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2].lowercase(Locale.ROOT)
            val seconds = when {
                unit.startsWith("hour") || unit.startsWith("hr") || unit.contains("ساع") -> amount * 3600
                unit.startsWith("min") || unit.contains("دقيق") || unit.contains("دقائ") -> amount * 60
                else -> amount
            }
            return setCountdownTimer(context, seconds, "Rabbit AI Timer", launchNow = launchImmediately)
        }

        // 4. Alarm
        val alarmMatch = Regex(
            """(?:set\s+(?:an\s+)?alarm\s+(?:for\s+|at\s+)?|اضبط\s+منبه\s+|منبه\s+)(\d{1,2})(?::(\d{2}))?\s*(am|pm|صباحا|مساء)?""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (alarmMatch != null) {
            var hour = (alarmMatch.groupValues[1].toIntOrNull() ?: 7).coerceIn(0, 23)
            val minute = (alarmMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
            val meridiem = alarmMatch.groupValues[3].lowercase(Locale.ROOT)
            if ((meridiem == "pm" || meridiem.contains("مساء")) && hour in 1..11) hour += 12
            if ((meridiem == "am" || meridiem.contains("صباح")) && hour == 12) hour = 0
            return setAlarmClock(context, hour, minute, launchNow = launchImmediately)
        }

        // 5. WhatsApp Direct Message (with number and/or message text)
        val waSendMatch = Regex(
            """^(?:send\s+(?:a\s+)?whatsapp\s+(?:message\s+)?(?:to\s+)?|whatsapp\s+|message\s+on\s+whatsapp\s+|ابعت\s+(?:رسالة\s+)?واتساب\s+(?:لـ?\s*)?|راسل\s+على\s+واتساب\s+)(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (waSendMatch != null) {
            val rest = waSendMatch.groupValues[1].trim()
            if (!rest.equals("app", ignoreCase = true) && !rest.equals("me", ignoreCase = true)) {
                return handleWhatsAppMessageCommand(context, rest, launchNow = launchImmediately)
            }
        }

        // 6. YouTube Search / Play on YouTube
        val ytMatch = Regex(
            """^(?:(?:open\s+youtube\s+and\s+)?search\s+(?:on\s+)?youtube\s+(?:for\s+)?|play\s+(.+?)\s+on\s+youtube|youtube\s+search\s+|(?:افتح\s+يوتيوب\s+و)?ابحث\s+في\s+يوتيوب\s+(?:عن\s+)?|شغل\s+(.+?)\s+على\s+يوتيوب)(.*)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (ytMatch != null) {
            val query = listOf(ytMatch.groupValues[1], ytMatch.groupValues[2], ytMatch.groupValues[3])
                .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            if (query.isNotBlank()) {
                return searchYouTube(context, query, launchNow = launchImmediately)
            }
        }

        // 7. External Google Maps Navigation (skip when user is asking for in-app Rabbit route, scooter map, or map layer)
        val navMatch = Regex(
            """^(?:navigate\s+to\s+|directions\s+to\s+|take\s+me\s+to\s+|open\s+google\s+maps\s+(?:for|to)\s+|وصلني\s+(?:إلى|لـ?|الي)\s+)(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (navMatch != null &&
            !lower.contains("scooter") &&
            !lower.contains("battery") &&
            !lower.contains("rabbit") &&
            !lower.contains("3d") &&
            !lower.contains("satellite") &&
            !lower.contains("hybrid") &&
            !lower.contains("from ")
        ) {
            val destination = navMatch.groupValues[1].trim()
            if (destination.isNotBlank()) {
                return navigateMaps(context, destination, launchNow = launchImmediately)
            }
        }

        // 8. Call / Dial phone number
        val callMatch = Regex(
            """^(?:call|dial|phone|اتصل\s+بـ?|اتصل\s+على|رن\s+على)\s+([+\d\s\-()]{3,})$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (callMatch != null) {
            return dialNumber(context, callMatch.groupValues[1].trim(), launchNow = launchImmediately)
        }

        // 9. Web Search
        val webSearchMatch = Regex(
            """^(?:search\s+(?:google\s+)?for\s+|google\s+|web\s+search\s+|ابحث\s+(?:في\s+جوجل\s+)?عن\s+)(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (webSearchMatch != null) {
            val q = webSearchMatch.groupValues[1].trim()
            if (q.isNotBlank()) return webSearch(context, q, launchNow = launchImmediately)
        }

        // 10. Open / Launch App, URL, Camera, or Settings
        val openMatch = Regex(
            """^(?:please\s+|can\s+you\s+|could\s+you\s+|hey\s+rabbit\s+|rabbit\s+)?(?:open|launch|start|run|go\s+to|switch\s+to|افتح|افتحي|شغل|شغلي|ادخل\s+على)\s+(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
        if (openMatch != null) {
            val target = openMatch.groupValues[1].trim()
                .removeSuffix(".")
                .removeSuffix("app")
                .removeSuffix("application")
                .removeSuffix("تطبيق")
                .trim()
            if (target.isBlank()) return null

            // Check explicit website domain (e.g. "open youtube.com" or "open google.com")
            if (target.matches(Regex("""^(https?://)?[a-zA-Z0-9\-]+\.[a-zA-Z]{2,}(/.*)?$"""))) {
                return openUrl(context, target, launchNow = launchImmediately)
            }

            // Check System shortcuts & Camera
            val systemResult = trySystemTargetShortcut(context, target, launchNow = launchImmediately)
            if (systemResult != null) return systemResult

            // Try launching installed app via alias or fuzzy PackageManager matching
            return launchAppByName(context, target, launchNow = launchImmediately)
        }

        return null
    }

    /**
     * Parses any [[ACTION:TYPE:PAYLOAD]] directives produced by Gemini AI (supports chained multi-task tags!),
     * runs them sequentially, and strips the tags from the user-visible response.
     */
    fun executeGeminiActionTags(context: Context, rawText: String): GeminiActionParseResult {
        val plannedResults = mutableListOf<DeviceActionResult>()
        var mapStyleCode: String? = null
        var mapSearchPlace: String? = null
        var mapRouteFrom: String? = null
        var mapRouteTo: String? = null

        val cleaned = ACTION_TAG_REGEX.replace(rawText) { match ->
            val type = match.groupValues[1].uppercase(Locale.ROOT)
            val payload = match.groupValues[2].trim()
            val actionRes = when (type) {
                "MAP_LAYER" -> {
                    val normalizedLayer = when (payload.uppercase(Locale.ROOT)) {
                        "3D", "3D_TILT", "TERRAIN_3D" -> "TERRAIN_3D"
                        "TERRAIN", "TOPO" -> "TERRAIN"
                        "SAT", "SATELLITE" -> "SATELLITE"
                        "HYBRID" -> "HYBRID"
                        "STANDARD", "LIGHT", "NORMAL" -> "STANDARD"
                        "DARK" -> "DARK"
                        else -> "DARK"
                    }
                    mapStyleCode = normalizedLayer
                    DeviceActionResult(
                        handled = true,
                        succeeded = true,
                        messageEn = "Switched map view to $normalizedLayer.",
                        messageAr = "تم تحويل الخريطة إلى $normalizedLayer.",
                        actionBadge = "Map: $normalizedLayer"
                    )
                }
                "MAP_SEARCH" -> if (payload.isNotBlank()) {
                    mapSearchPlace = payload
                    DeviceActionResult(
                        handled = true,
                        succeeded = true,
                        messageEn = "Searching \"$payload\" on Rabbit Map.",
                        messageAr = "جاري البحث عن \"$payload\" على الخريطة.",
                        actionBadge = "Map Search: $payload"
                    )
                } else null
                "MAP_ROUTE" -> if (payload.isNotBlank()) {
                    val parts = payload.split("|", "->", "→", limit = 2).map { it.trim() }.filter { it.isNotBlank() }
                    if (parts.size >= 2) {
                        mapRouteFrom = parts[0]
                        mapRouteTo = parts[1]
                        DeviceActionResult(
                            handled = true,
                            succeeded = true,
                            messageEn = "Showing route ${parts[0]} → ${parts[1]} on Rabbit Map.",
                            messageAr = "عرض المسار ${parts[0]} ← ${parts[1]} على الخريطة.",
                            actionBadge = "Route: ${parts[0]} → ${parts[1]}"
                        )
                    } else {
                        mapSearchPlace = parts.first()
                        DeviceActionResult(
                            handled = true,
                            succeeded = true,
                            messageEn = "Showing ${parts.first()} on Rabbit Map.",
                            messageAr = "عرض ${parts.first()} على الخريطة.",
                            actionBadge = "Map: ${parts.first()}"
                        )
                    }
                } else null
                "OPEN_APP" -> if (payload.isNotBlank()) {
                    trySystemTargetShortcut(context, payload, launchNow = false)
                        ?: launchAppByName(context, payload, launchNow = false)
                } else null
                "OPEN_WHATSAPP" -> launchAppByName(context, "WhatsApp", launchNow = false)
                "WHATSAPP_SEARCH" -> if (payload.isNotBlank()) {
                    searchInWhatsApp(context, payload, launchNow = false)
                } else launchAppByName(context, "WhatsApp", launchNow = false)
                "WHATSAPP_SEND" -> if (payload.isNotBlank()) {
                    handleWhatsAppMessageCommand(context, payload, launchNow = false)
                } else launchAppByName(context, "WhatsApp", launchNow = false)
                "OPEN_YOUTUBE" -> if (payload.isNotBlank()) {
                    searchYouTube(context, payload, launchNow = false)
                } else launchAppByName(context, "YouTube", launchNow = false)
                "NAVIGATE", "OPEN_MAPS" -> if (payload.isNotBlank()) {
                    mapSearchPlace = payload
                    DeviceActionResult(
                        handled = true,
                        succeeded = true,
                        messageEn = "Showing \"$payload\" on Rabbit Map.",
                        messageAr = "عرض \"$payload\" على الخريطة.",
                        actionBadge = "Map: $payload"
                    )
                } else null
                "CALL", "DIAL" -> if (payload.isNotBlank()) dialNumber(context, payload, launchNow = false) else null
                "WEB_SEARCH" -> if (payload.isNotBlank()) webSearch(context, payload, launchNow = false) else null
                "OPEN_URL" -> if (payload.isNotBlank()) openUrl(context, payload, launchNow = false) else null
                "SET_TIMER" -> {
                    val parts = payload.split("|", ":", limit = 2)
                    val sec = parts[0].trim().toIntOrNull() ?: 60
                    val label = parts.getOrNull(1)?.trim()?.ifBlank { "Rabbit AI Timer" } ?: "Rabbit AI Timer"
                    setCountdownTimer(context, sec, label, launchNow = false)
                }
                "SET_ALARM" -> {
                    val parts = payload.split(":", limit = 2)
                    val h = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 59)
                    setAlarmClock(context, h, m, launchNow = false)
                }
                "COPY_CLIPBOARD" -> if (payload.isNotBlank()) copyTextToClipboard(context, payload) else null
                "FLASHLIGHT" -> setFlashlight(context, enable = !payload.equals("OFF", ignoreCase = true))
                "OPEN_CAMERA", "TAKE_PHOTO" -> openCamera(
                    context,
                    isPhotoCapture = (type == "TAKE_PHOTO"),
                    launchNow = false
                )
                else -> null
            }
            if (actionRes != null && actionRes.handled) {
                plannedResults.add(actionRes)
            }
            ""
        }.trim()

        val finalized = if (plannedResults.size > 1) {
            val combined = dispatchMultiStepPlan(context, plannedResults)
            combined.steps.ifEmpty { plannedResults }
        } else if (plannedResults.size == 1) {
            val single = plannedResults.first()
            val finalSingle = single.launchIntent?.let { intent ->
                val ok = startSafe(context, intent)
                single.copy(succeeded = single.succeeded && ok)
            } ?: single
            listOf(finalSingle)
        } else {
            emptyList()
        }

        val mapCommand = if (mapStyleCode != null || mapSearchPlace != null || mapRouteTo != null) {
            InAppMapCommand(
                nonce = System.currentTimeMillis(),
                targetStyleCode = mapStyleCode,
                searchPlace = mapSearchPlace,
                routeFrom = mapRouteFrom,
                routeTo = mapRouteTo
            )
        } else {
            null
        }

        return GeminiActionParseResult(
            cleanedText = cleaned,
            executedActions = finalized,
            inAppMapCommand = mapCommand
        )
    }

    private fun trySystemTargetShortcut(
        context: Context,
        rawTarget: String,
        launchNow: Boolean = true
    ): DeviceActionResult? {
        val t = rawTarget.lowercase(Locale.ROOT).trim()
        return when {
            t == "camera" || t == "كاميرا" || t == "الكاميرا" || t.contains("selfie") ->
                openCamera(context, isPhotoCapture = t.contains("selfie") || t.contains("pic") || t.contains("photo"), launchNow = launchNow)
            t == "settings" || t == "system settings" || t == "الاعدادات" || t == "الإعدادات" ->
                launchSettingsAction(context, Settings.ACTION_SETTINGS, "Settings", "الإعدادات", launchNow = launchNow)
            t.contains("wifi") || t.contains("wi-fi") || t.contains("واي فاي") ->
                launchSettingsAction(context, Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings", "إعدادات الواي فاي", launchNow = launchNow)
            t.contains("bluetooth") || t.contains("بلوتوث") ->
                launchSettingsAction(context, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings", "إعدادات البلوتوث", launchNow = launchNow)
            t.contains("default assistant") || t.contains("digital assistant") || t.contains("assistant settings") -> {
                val ok = if (launchNow) AssistantRoleHelper.openDefaultAssistantSettingsPage(context) else false
                val intent = if (!launchNow) {
                    AssistantRoleHelper.createDefaultAssistantSettingsIntents(Build.MANUFACTURER, newTask = true).firstOrNull()
                } else null
                DeviceActionResult(
                    handled = true,
                    succeeded = if (launchNow) ok else intent != null,
                    messageEn = "Opening Default Digital Assistant settings.",
                    messageAr = "جاري فتح صفحة إعدادات المساعد الرقمي الافتراضي.",
                    actionBadge = "Default Assistant Settings",
                    launchIntent = intent
                )
            }
            t == "phone" || t == "dialer" || t == "الهاتف" || t == "الاتصال" -> {
                val intent = Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                val ok = if (launchNow) startSafe(context, intent) else true
                DeviceActionResult(
                    handled = true,
                    succeeded = ok,
                    messageEn = if (ok) "Opening Phone dialer..." else "Unable to open Phone dialer.",
                    messageAr = if (ok) "جاري فتح تطبيق الهاتف..." else "تعذر فتح الهاتف.",
                    actionBadge = "Phone",
                    launchIntent = intent
                )
            }
            t == "messages" || t == "sms" || t == "الرسائل" -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_MESSAGING)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val ok = if (launchNow) startSafe(context, intent) else true
                DeviceActionResult(
                    handled = true,
                    succeeded = ok,
                    messageEn = if (ok) "Opening Messages..." else "Unable to open Messages app.",
                    messageAr = if (ok) "جاري فتح الرسائل..." else "تعذر فتح الرسائل.",
                    actionBadge = "Messages",
                    launchIntent = intent
                )
            }
            else -> null
        }
    }

    fun launchAppByName(
        context: Context,
        requestedName: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val pm = context.packageManager
        val normalizedQuery = normalizeAppQuery(requestedName)

        // 1. Check curated aliases & well-known packages first
        val matchedAlias = KNOWN_APPS.firstOrNull { alias ->
            alias.aliases.any { a ->
                val normAlias = normalizeAppQuery(a)
                normalizedQuery == normAlias ||
                    normalizedQuery.contains(normAlias) ||
                    normAlias == normalizedQuery
            }
        }
        if (matchedAlias != null) {
            for (pkg in matchedAlias.packageIds) {
                val launchIntent = pm.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launchIntent != null && (!launchNow || startSafe(context, launchIntent))) {
                    return DeviceActionResult(
                        handled = true,
                        succeeded = true,
                        messageEn = "Opening ${matchedAlias.canonicalName}...",
                        messageAr = "جاري فتح ${matchedAlias.canonicalName}...",
                        actionBadge = "Opened ${matchedAlias.canonicalName}",
                        launchedPackage = pkg,
                        launchIntent = launchIntent
                    )
                }
            }
        }

        val resolveInfos = queryLauncherActivitiesCompat(pm)

        var bestPkg: String? = null
        var bestLabel: String? = null
        var bestScore = 0

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            val label = info.loadLabel(pm)?.toString().orEmpty()
            val normLabel = normalizeAppQuery(label)
            val normPkg = normalizeAppQuery(pkg.substringAfterLast('.'))

            val score = when {
                normLabel == normalizedQuery && normalizedQuery.isNotBlank() -> 100
                normLabel.startsWith(normalizedQuery) && normalizedQuery.length >= 2 -> 85
                normLabel.contains(normalizedQuery) && normalizedQuery.length >= 2 -> 75
                normalizedQuery.contains(normLabel) && normLabel.length >= 3 -> 70
                normPkg == normalizedQuery && normalizedQuery.length >= 2 -> 65
                normPkg.contains(normalizedQuery) && normalizedQuery.length >= 3 -> 55
                else -> 0
            }
            if (score > bestScore) {
                bestScore = score
                bestPkg = pkg
                bestLabel = label.ifBlank { pkg }
            }
        }

        if (bestPkg != null && bestScore >= 55) {
            val launchIntent = pm.getLaunchIntentForPackage(bestPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null && (!launchNow || startSafe(context, launchIntent))) {
                val appDisplay = bestLabel ?: requestedName
                return DeviceActionResult(
                    handled = true,
                    succeeded = true,
                    messageEn = "Opening $appDisplay...",
                    messageAr = "جاري فتح $appDisplay...",
                    actionBadge = "Opened $appDisplay",
                    launchedPackage = bestPkg,
                    launchIntent = launchIntent
                )
            }
        }

        val displayTarget = matchedAlias?.canonicalName ?: requestedName
        return DeviceActionResult(
            handled = true,
            succeeded = false,
            messageEn = "$displayTarget isn't installed on this device yet.",
            messageAr = "تطبيق $displayTarget غير مثبت على هذا الجهاز حالياً.",
            actionBadge = "$displayTarget Not Installed"
        )
    }

    private fun searchInWhatsApp(
        context: Context,
        query: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val cleanQuery = query.trim().removeSuffix(".").trim()
        copyTextToClipboard(context, cleanQuery)

        val digitsOnly = cleanQuery.replace(Regex("""[^\d+]"""), "")
        if (digitsOnly.length >= 7) {
            val cleanNumber = digitsOnly.removePrefix("+")
            val chatIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (!launchNow || startSafe(context, chatIntent)) {
                return DeviceActionResult(
                    handled = true,
                    succeeded = true,
                    messageEn = "Opening WhatsApp chat for $cleanQuery...",
                    messageAr = "جاري فتح محادثة واتساب للرقم $cleanQuery...",
                    actionBadge = "WhatsApp: $cleanQuery",
                    launchedPackage = "com.whatsapp",
                    launchIntent = chatIntent
                )
            }
        }

        val pm = context.packageManager
        val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { pm.getLaunchIntentForPackage(it) != null }
        val launchIntent = waPkg?.let {
            pm.getLaunchIntentForPackage(it)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("query", cleanQuery)
            }
        }

        if (launchIntent != null && (!launchNow || startSafe(context, launchIntent))) {
            return DeviceActionResult(
                handled = true,
                succeeded = true,
                messageEn = "Opening WhatsApp — search for \"$cleanQuery\" (copied to clipboard for 1-tap paste).",
                messageAr = "جاري فتح واتساب للبحث عن \"$cleanQuery\" (تم نسخه للحافظة للصق الفوري).",
                actionBadge = "WhatsApp Search: $cleanQuery",
                launchedPackage = waPkg,
                launchIntent = launchIntent
            )
        }

        return DeviceActionResult(
            handled = true,
            succeeded = false,
            messageEn = "WhatsApp isn't installed on this device yet. \"$cleanQuery\" was copied to clipboard.",
            messageAr = "تطبيق واتساب غير مثبت حالياً. تم نسخ \"$cleanQuery\" للحافظة.",
            actionBadge = "WhatsApp Not Installed"
        )
    }

    private fun copyTextToClipboard(context: Context, text: String): DeviceActionResult {
        val ok = try {
            val cm = ContextCompat.getSystemService(context, ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText("Rabbit AI", text))
            cm != null
        } catch (_: Exception) {
            false
        }
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Copied \"$text\" to clipboard." else "Could not access clipboard.",
            messageAr = if (ok) "تم نسخ \"$text\" إلى الحافظة." else "تعذر النسخ للحافظة.",
            actionBadge = "Copied"
        )
    }

    private fun handleWhatsAppMessageCommand(
        context: Context,
        commandBody: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val phoneExtract = Regex("""([+\d][\d\s\-]{5,})""").find(commandBody)
        val rawDigits = phoneExtract?.value?.replace(Regex("""[^\d+]"""), "").orEmpty()
        val messageText = commandBody
            .replace(phoneExtract?.value.orEmpty(), "")
            .replace(Regex("""^\s*(?:saying|that|text|message|:|\||بأن|نص|رسالة)\s*""", RegexOption.IGNORE_CASE), "")
            .trim()

        if (rawDigits.length >= 6) {
            val cleanNumber = rawDigits.removePrefix("+")
            val waUri = Uri.parse(
                "https://wa.me/$cleanNumber" +
                    if (messageText.isNotBlank()) "?text=${Uri.encode(messageText)}" else ""
            )
            val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (!launchNow || startSafe(context, intent)) {
                return DeviceActionResult(
                    handled = true,
                    succeeded = true,
                    messageEn = "Opening WhatsApp chat with $rawDigits...",
                    messageAr = "جاري فتح محادثة واتساب مع $rawDigits...",
                    actionBadge = "WhatsApp Chat",
                    launchedPackage = "com.whatsapp",
                    launchIntent = intent
                )
            }
        }

        if (messageText.isNotBlank()) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, messageText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (!launchNow || startSafe(context, sendIntent)) {
                return DeviceActionResult(
                    handled = true,
                    succeeded = true,
                    messageEn = "Opened WhatsApp with your message ready to send.",
                    messageAr = "تم فتح واتساب وتجهيز رسالتك للإرسال.",
                    actionBadge = "WhatsApp Message",
                    launchedPackage = "com.whatsapp",
                    launchIntent = sendIntent
                )
            }
        }

        return launchAppByName(context, "WhatsApp", launchNow = launchNow)
    }

    private fun searchYouTube(
        context: Context,
        query: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val appIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webUri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolvedIntent = if (isIntentResolvableCompat(context.packageManager, appIntent)) appIntent else webIntent
        val ok = if (launchNow) (startSafe(context, appIntent) || startSafe(context, webIntent)) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Searching YouTube for \"$query\"..." else "Unable to open YouTube search.",
            messageAr = if (ok) "جاري البحث في يوتيوب عن \"$query\"..." else "تعذر فتح يوتيوب.",
            actionBadge = "YouTube: $query",
            launchIntent = resolvedIntent
        )
    }

    private fun navigateMaps(
        context: Context,
        destination: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(destination)}")).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(destination)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webMapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${Uri.encode(destination)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chosen = when {
            isIntentResolvableCompat(context.packageManager, navIntent) -> navIntent
            isIntentResolvableCompat(context.packageManager, geoIntent) -> geoIntent
            else -> webMapsIntent
        }
        val ok = if (launchNow) (startSafe(context, navIntent) || startSafe(context, geoIntent) || startSafe(context, webMapsIntent)) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Starting directions to $destination..." else "Unable to launch Maps.",
            messageAr = if (ok) "جاري تشغيل الاتجاهات إلى $destination..." else "تعذر فتح الخرائط.",
            actionBadge = "Maps: $destination",
            launchIntent = chosen
        )
    }

    private fun dialNumber(
        context: Context,
        number: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val clean = number.replace(Regex("""[^\d+*#]"""), "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = if (launchNow) startSafe(context, intent) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Opening dialer for $clean..." else "Unable to open Phone dialer.",
            messageAr = if (ok) "جاري تجهيز الاتصال بالرقم $clean..." else "تعذر فتح الاتصال.",
            actionBadge = "Dial $clean",
            launchIntent = intent
        )
    }

    private fun webSearch(
        context: Context,
        query: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chosen = if (isIntentResolvableCompat(context.packageManager, searchIntent)) searchIntent else browserIntent
        val ok = if (launchNow) (startSafe(context, searchIntent) || startSafe(context, browserIntent)) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Searching Google for \"$query\"..." else "Unable to open web search.",
            messageAr = if (ok) "جاري البحث عن \"$query\"..." else "تعذر فتح البحث.",
            actionBadge = "Search: $query",
            launchIntent = chosen
        )
    }

    private fun openUrl(
        context: Context,
        url: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = if (launchNow) startSafe(context, intent) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Opening $normalized..." else "Unable to open $normalized.",
            messageAr = if (ok) "جاري فتح $normalized..." else "تعذر فتح الرابط.",
            actionBadge = url,
            launchIntent = intent
        )
    }

    private fun setCountdownTimer(
        context: Context,
        seconds: Int,
        label: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = if (launchNow) startSafe(context, intent) else true
        val humanDuration = when {
            seconds >= 3600 -> "${seconds / 3600}h"
            seconds >= 60 -> "${seconds / 60}m"
            else -> "${seconds}s"
        }
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Timer set for $humanDuration." else "Unable to open Clock timer.",
            messageAr = if (ok) "تم ضبط المؤقت لمدة $humanDuration." else "تعذر ضبط المؤقت.",
            actionBadge = "Timer $humanDuration",
            launchIntent = intent
        )
    }

    private fun setAlarmClock(
        context: Context,
        hour: Int,
        minute: Int,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Rabbit AI Alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = if (launchNow) startSafe(context, intent) else true
        val timeText = String.format(Locale.US, "%02d:%02d", hour, minute)
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Alarm set for $timeText." else "Unable to set alarm.",
            messageAr = if (ok) "تم ضبط المنبه على الساعة $timeText." else "تعذر ضبط المنبه.",
            actionBadge = "Alarm $timeText",
            launchIntent = intent
        )
    }

    private fun openCamera(
        context: Context,
        isPhotoCapture: Boolean = false,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val stillIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chosen = if (isIntentResolvableCompat(context.packageManager, stillIntent)) stillIntent else captureIntent
        val ok = if (launchNow) (startSafe(context, stillIntent) || startSafe(context, captureIntent)) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = when {
                !ok -> "Unable to open Camera."
                isPhotoCapture -> "Opening Camera ready to capture a photo..."
                else -> "Opening Camera..."
            },
            messageAr = when {
                !ok -> "تعذر فتح الكاميرا."
                isPhotoCapture -> "جاري فتح الكاميرا لالتقاط صورة..."
                else -> "جاري فتح الكاميرا..."
            },
            actionBadge = if (isPhotoCapture) "Camera Photo" else "Camera",
            launchIntent = chosen
        )
    }

    private fun setFlashlight(context: Context, enable: Boolean): DeviceActionResult {
        return try {
            val cameraManager = ContextCompat.getSystemService(context, CameraManager::class.java)
            val torchCameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraManager != null && torchCameraId != null) {
                cameraManager.setTorchMode(torchCameraId, enable)
                DeviceActionResult(
                    handled = true,
                    succeeded = true,
                    messageEn = if (enable) "Flashlight turned ON." else "Flashlight turned OFF.",
                    messageAr = if (enable) "تم تشغيل الكشاف." else "تم إطفاء الكشاف.",
                    actionBadge = if (enable) "Flashlight ON" else "Flashlight OFF"
                )
            } else {
                DeviceActionResult(
                    handled = true,
                    succeeded = false,
                    messageEn = "No flashlight hardware detected on this device.",
                    messageAr = "لا يتوفر كشاف على هذا الجهاز.",
                    actionBadge = "No Flashlight"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Torch toggle failed", e)
            DeviceActionResult(
                handled = true,
                succeeded = false,
                messageEn = "Unable to toggle flashlight on this device.",
                messageAr = "تعذر التحكم في الكشاف على هذا الجهاز.",
                actionBadge = "Flashlight Unavailable"
            )
        }
    }

    private fun launchSettingsAction(
        context: Context,
        action: String,
        labelEn: String,
        labelAr: String,
        launchNow: Boolean = true
    ): DeviceActionResult {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val ok = if (launchNow) startSafe(context, intent) else true
        return DeviceActionResult(
            handled = true,
            succeeded = ok,
            messageEn = if (ok) "Opening $labelEn..." else "Unable to open $labelEn.",
            messageAr = if (ok) "جاري فتح $labelAr..." else "تعذر فتح $labelAr.",
            actionBadge = labelEn,
            launchIntent = intent
        )
    }

    private fun queryLauncherActivitiesCompat(pm: PackageManager): List<android.content.pm.ResolveInfo> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isIntentResolvableCompat(pm: PackageManager, intent: Intent): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0)) != null
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, 0) != null
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun startSafe(context: Context, intent: Intent): Boolean {
        return try {
            ContextCompat.startActivity(context, intent, null)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch intent ${intent.action}: ${e.message}")
            false
        }
    }

    internal fun normalizeAppQuery(input: String): String {
        return input.lowercase(Locale.ROOT)
            .replace(Regex("""[\s\-_.'’"!?؟،,]+"""), "")
            .trim()
    }
}
