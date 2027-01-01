package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.ui.RabbitChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FinishReason
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class RabbitEnterpriseAiEngine {

    companion object {
        private const val TAG = "RabbitEnterpriseAi"

        // Public user-facing Rabbit AI model IDs (all 5 active & free for a limited time)
        const val MODEL_RABBIT_4_HELIUM = "rabbit-4-helium"
        const val MODEL_RABBIT_4_CARBON = "rabbit-4-carbon"
        const val MODEL_RABBIT_4_HYDROGEN = "rabbit-4-hydrogen"
        const val MODEL_RABBIT_35_FLASH = "rabbit-3.5-flash"
        const val MODEL_RABBIT_PRO_MAX = "rabbit-pro-max"

        // Verified real Firebase AI Logic backend model IDs
        // - gemini-3.5-flash-lite supports MINIMAL, LOW, MEDIUM, HIGH
        // - gemini-4-hydrogen and gemini-3.8-flash support LOW, MEDIUM, HIGH (NEVER MINIMAL)
        private const val BACKEND_LITE = "gemini-3.5-flash-lite"
        private const val BACKEND_HYDROGEN = "gemini-4-hydrogen"
        private const val BACKEND_FLASH = "gemini-3.8-flash"

        const val MODEL_IMAGE_NANO_BANANA = "gemini-nano-banana-2.1"
        const val MODEL_IMAGE_PRO = "gemini-3-pro-image"
        const val MODEL_IMAGE_FLUX_SCHNELL = "flux-1-schnell-hd"
        const val MODEL_IMAGE_FREE_CLOUD = "free-cloud-flux"
        const val IMAGE_ERROR_REPORT_MESSAGE =
            "Error 404: Head to the Instagram Rabbit AI account and report.. Use code: 2514."

        // All 5 Rabbit AI models are currently free for a limited time
        val PRO_LOCKED_MODELS: Set<String> = emptySet()

        fun isProModel(modelId: String?): Boolean =
            modelId?.trim()?.lowercase() in PRO_LOCKED_MODELS

        fun displayNameFor(modelId: String): String = when (modelId.trim().lowercase()) {
            MODEL_RABBIT_4_HELIUM, BACKEND_LITE -> "Rabbit 4 Helium"
            MODEL_RABBIT_4_CARBON, "gemini-4-carbon" -> "Rabbit 4 Carbon"
            MODEL_RABBIT_4_HYDROGEN, BACKEND_HYDROGEN, "gemini-4-oxygen", "gemini-4-argon" -> "Rabbit 4 Hydrogen"
            MODEL_RABBIT_35_FLASH, BACKEND_FLASH -> "Rabbit 3.5 Flash"
            MODEL_RABBIT_PRO_MAX -> "Rabbit Pro Max"
            MODEL_IMAGE_NANO_BANANA -> "Nano Banana 2.1 Image"
            MODEL_IMAGE_PRO -> "Nano Banana Pro 4K"
            MODEL_IMAGE_FLUX_SCHNELL -> "FLUX.1 HD Studio"
            MODEL_IMAGE_FREE_CLOUD -> "Rabbit AI Studio HD"
            else -> "Rabbit Pro Max"
        }

        fun isQuotaOrBillingError(error: Throwable): Boolean {
            val msg = collectCauseMessages(error)
            return msg.contains("quota") ||
                msg.contains("exhausted") ||
                msg.contains("resource_exhausted") ||
                msg.contains("billing") ||
                msg.contains("blaze") ||
                msg.contains("429") ||
                msg.contains("limit: 0") ||
                msg.contains("free_tier") ||
                msg.contains("403")
        }

        private fun collectCauseMessages(error: Throwable): String {
            val sb = StringBuilder()
            var cur: Throwable? = error
            var depth = 0
            while (cur != null && depth < 4) {
                cur.message?.let { sb.append(' ').append(it) }
                sb.append(' ').append(cur.javaClass.simpleName)
                cur = cur.cause
                depth++
            }
            return sb.toString().lowercase()
        }

        fun extractReadableErrorMessage(error: Throwable, isArabic: Boolean = false): String {
            val combined = collectCauseMessages(error)
            return when {
                combined.contains("app check") || combined.contains("token is invalid") || combined.contains("attestation") ->
                    if (isArabic) "تعذر التحقق من أمان Firebase (App Check). تأكد من اتصال التطبيق بالإنترنت أو إعادة فتح التطبيق وحاول مجدداً."
                    else "Firebase security verification (App Check) failed for this build. Please reopen the app and try again."
                combined.contains("api key") || combined.contains("invalid_api_key") || combined.contains("permission_denied") || combined.contains("403") ->
                    if (isArabic) "تم رفض الاتصال بخدمة Firebase AI حالياً. تحقق من إعدادات المشروع أو حاول مرة أخرى لاحقاً."
                    else "Access to Firebase AI was temporarily denied. Please check your project configuration or try again shortly."
                combined.contains("quota") || combined.contains("429") || combined.contains("resource_exhausted") ->
                    if (isArabic) "تم الوصول إلى الحد المؤقت للطلبات. انتظر لحظات وحاول مجدداً."
                    else "AI service is busy (rate limit reached). Please wait a moment and try again."
                combined.contains("unable to resolve host") || combined.contains("failed to connect") || combined.contains("network") ->
                    if (isArabic) "تعذر الاتصال بالإنترنت. تحقق من الشبكة وحاول مرة أخرى."
                    else "Network connection error. Please check your internet and try again."
                combined.contains("timeout") || combined.contains("timed out") || combined.contains("deadline exceeded") ->
                    if (isArabic) "استغرق الرد وقتاً أطول من المعتاد. يرجى المحاولة مرة أخرى."
                    else "The AI response timed out. Please try again."
                else -> {
                    val raw = error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: error.message?.takeIf { it.isNotBlank() }
                        ?: ""
                    val cleaned = raw
                        .replace(Regex("^(?:com\\.google\\.firebase\\.[A-Za-z0-9_.]+:?\\s*)+"), "")
                        .replace(Regex("^(?:Firebase\\s*Runtime\\s*error:?\\s*|RuntimeException:?\\s*)", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (cleaned.isNotBlank() && !cleaned.equals("Firebase Runtime error", ignoreCase = true)) {
                        cleaned.take(180)
                    } else {
                        if (isArabic) "حدث خطأ مؤقت أثناء التواصل مع Rabbit AI. يرجى المحاولة مرة أخرى."
                        else "Rabbit AI hit a temporary service error. Please try again."
                    }
                }
            }
        }
    }

    // Lazily cached GenerativeModel instances (never evaluated eagerly at construction time)
    private val defaultModel by lazy {
        Firebase.ai.generativeModel(
            modelName = BACKEND_LITE,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE_NANO_BANANA,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
            }
        )
    }

    private val proImageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE_PRO,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
            }
        )
    }

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private data class CachedDiagnosis(
        val result: ExecutiveDiagnosticResult,
        val timestampMs: Long
    )

    private val fastResponseCache = ConcurrentHashMap<String, CachedDiagnosis>()

    fun clearFastCache() {
        fastResponseCache.clear()
    }

    // Verified backend model routing: maps every user-facing Rabbit AI model to real working
    // Firebase AI Logic backend models and valid ThinkingLevel settings (never MINIMAL on 4-hydrogen/3.8-flash).
    private fun buildBackendAttempts(
        normalizedUserModel: String,
        query: String,
        hasImages: Boolean,
        isVoiceWakeMode: Boolean
    ): List<Pair<String, ThinkingLevel>> {
        val isDeep = isDeepReasoningQuery(query, hasImages)
        val isQuick = !hasImages && (isVoiceWakeMode || query.length < 90)
        return when (normalizedUserModel) {
            MODEL_RABBIT_4_HELIUM -> listOf(
                BACKEND_LITE to ThinkingLevel.MINIMAL,
                BACKEND_HYDROGEN to ThinkingLevel.LOW
            )
            MODEL_RABBIT_4_CARBON -> listOf(
                BACKEND_HYDROGEN to ThinkingLevel.MEDIUM,
                BACKEND_HYDROGEN to ThinkingLevel.LOW,
                BACKEND_FLASH to ThinkingLevel.LOW,
                BACKEND_LITE to ThinkingLevel.MINIMAL
            )
            MODEL_RABBIT_4_HYDROGEN -> listOf(
                BACKEND_HYDROGEN to ThinkingLevel.LOW,
                BACKEND_FLASH to ThinkingLevel.LOW,
                BACKEND_LITE to ThinkingLevel.MINIMAL
            )
            MODEL_RABBIT_35_FLASH -> listOf(
                BACKEND_FLASH to ThinkingLevel.LOW,
                BACKEND_HYDROGEN to ThinkingLevel.LOW,
                BACKEND_LITE to ThinkingLevel.MINIMAL
            )
            MODEL_RABBIT_PRO_MAX -> when {
                isDeep -> listOf(
                    BACKEND_HYDROGEN to ThinkingLevel.MEDIUM,
                    BACKEND_HYDROGEN to ThinkingLevel.LOW,
                    BACKEND_FLASH to ThinkingLevel.LOW,
                    BACKEND_LITE to ThinkingLevel.MINIMAL
                )
                isQuick -> listOf(
                    BACKEND_LITE to ThinkingLevel.MINIMAL,
                    BACKEND_HYDROGEN to ThinkingLevel.LOW,
                    BACKEND_FLASH to ThinkingLevel.LOW
                )
                else -> listOf(
                    BACKEND_HYDROGEN to ThinkingLevel.LOW,
                    BACKEND_FLASH to ThinkingLevel.LOW,
                    BACKEND_LITE to ThinkingLevel.MINIMAL
                )
            }
            else -> listOf(
                BACKEND_HYDROGEN to ThinkingLevel.LOW,
                BACKEND_FLASH to ThinkingLevel.LOW,
                BACKEND_LITE to ThinkingLevel.MINIMAL
            )
        }
    }

    private fun isTransientFailoverError(error: Exception): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException || error is TimeoutCancellationException) {
            return true
        }
        val msg = collectCauseMessages(error)
        if (msg.contains("app check") || msg.contains("token is invalid")) {
            return false
        }
        if (Regex("\\b(?:401|403)\\b").containsMatchIn(msg) &&
            !msg.contains("not found") &&
            !msg.contains("unsupported")
        ) {
            return false
        }
        if (error is ServerException) {
            return true
        }
        return listOf(
            "timeout", "timed out", "temporarily", "network", "unable to resolve host",
            "failed to connect", "500", "502", "503", "429", "504", "404", "not found",
            "unsupported", "overloaded", "unavailable", "quota", "resource exhausted",
            "resource_exhausted", "high demand", "rate limit", "too many requests",
            "deadline exceeded", "runtime error", "unknownexception", "internal"
        ).any { it in msg }
    }

    internal fun detectEffectiveArabic(isArabicFlag: Boolean, userQuery: String): Boolean {
        return isArabicFlag || userQuery.any { it in '\u0600'..'\u06FF' }
    }

    private fun isDeepReasoningQuery(query: String, hasImages: Boolean): Boolean {
        if (hasImages) return true
        val lower = query.lowercase()
        return lower.length > 260 ||
            lower.contains("architecture") ||
            lower.contains("unit economics") ||
            lower.contains("algorithm") ||
            lower.contains("explain why") ||
            lower.contains("compare") ||
            lower.contains("kotlin") ||
            lower.contains("python") ||
            lower.contains("javascript") ||
            lower.contains("typescript") ||
            lower.contains("html") ||
            lower.contains("sql") ||
            lower.contains("برمجة") ||
            lower.contains("كود") ||
            lower.contains("شرح مفصل")
    }

    private fun resolveModelInstance(
        backendModelId: String,
        thinkingLevel: ThinkingLevel,
        systemInstructionText: String,
        temperature: Float,
        applyThinkingConfig: Boolean = true
    ): GenerativeModel {
        val cleanId = backendModelId.ifBlank { BACKEND_HYDROGEN }
        val safeLevel = if (cleanId != BACKEND_LITE && thinkingLevel == ThinkingLevel.MINIMAL) {
            ThinkingLevel.LOW
        } else {
            thinkingLevel
        }
        val cacheKey = "${cleanId}|${safeLevel}|${temperature}|${applyThinkingConfig}|${systemInstructionText.hashCode()}"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = cleanId,
                generationConfig = generationConfig {
                    this.temperature = temperature.coerceIn(0.0f, 1.5f)
                    maxOutputTokens = 8192
                    if (applyThinkingConfig) {
                        thinkingConfig = thinkingConfig {
                            this.thinkingLevel = safeLevel
                        }
                    }
                },
                systemInstruction = if (systemInstructionText.isNotBlank()) {
                    content { text(systemInstructionText) }
                } else {
                    null
                }
            )
        }
    }

    private fun needsContinuation(
        text: String,
        finishReason: FinishReason?,
        interruptedMidway: Boolean
    ): Boolean {
        val trimmed = text.trimEnd()
        if (trimmed.isBlank()) return false
        if (finishReason == FinishReason.MAX_TOKENS) return true
        if (interruptedMidway) return true
        val fenceCount = Regex("```").findAll(trimmed).count()
        if (fenceCount % 2 != 0) return true
        return false
    }

    private fun appendContinuationCleanly(existing: String, addition: String): String {
        val cleanAdd = addition.trimStart()
        if (cleanAdd.isBlank()) return existing
        val tail = existing.takeLast(minOf(40, existing.length))
        if (tail.isNotBlank() && cleanAdd.startsWith(tail)) {
            return existing + cleanAdd.removePrefix(tail)
        }
        val needsSpace = existing.isNotEmpty() &&
            !existing.last().isWhitespace() &&
            !cleanAdd.first().isWhitespace() &&
            cleanAdd.first() !in listOf('.', ',', '!', '?', '؟', '؛', ':', ';', ')')
        return if (needsSpace) "$existing $cleanAdd" else "$existing$cleanAdd"
    }

    suspend fun diagnoseQuery(
        userQuery: String,
        history: List<RabbitChatMessage> = emptyList(),
        isArabic: Boolean = false,
        userName: String = "",
        preferredModel: String? = null,
        customPrompt: String? = null,
        temperature: Float = 0.5f,
        attachedImages: List<Bitmap> = emptyList(),
        isVoiceWakeMode: Boolean = false,
        isProUnlocked: Boolean = false,
        isVerifiedOwner: Boolean = false
    ): ExecutiveDiagnosticResult {
        val cleanQuery = userQuery.trim()
        val effectiveIsArabic = detectEffectiveArabic(isArabic, cleanQuery)
        val effectivePrompt = if (cleanQuery.isBlank() && attachedImages.isNotEmpty()) {
            if (effectiveIsArabic) {
                "حلل هذه الصورة بالتفصيل وأجب عن أي سؤال أو مشكلة واضحة فيها."
            } else {
                "Analyze the attached image carefully and provide helpful, actionable insights."
            }
        } else {
            cleanQuery
        }

        val normalizedPreferred = normalizeSupportedModel(preferredModel)

        val systemInstructionText = buildSystemPrompt(
            isArabic = effectiveIsArabic,
            userName = userName,
            customPrompt = customPrompt,
            userQuery = effectivePrompt,
            history = history,
            isVoiceWakeMode = isVoiceWakeMode,
            isProMode = isProUnlocked || normalizedPreferred == MODEL_RABBIT_PRO_MAX || normalizedPreferred == MODEL_RABBIT_4_CARBON,
            selectedModelId = normalizedPreferred,
            isVerifiedOwner = isVerifiedOwner
        )

        val attemptsToTry = buildBackendAttempts(
            normalizedUserModel = normalizedPreferred,
            query = effectivePrompt,
            hasImages = attachedImages.isNotEmpty(),
            isVoiceWakeMode = isVoiceWakeMode
        )

        var lastException: Exception? = null

        for ((attemptIndex, attempt) in attemptsToTry.withIndex()) {
            val (backendModelId, targetLevel) = attempt
            currentCoroutineContext().ensureActive()
            val attemptTimeoutMs = if (attemptIndex == 0) 20_000L else 28_000L
            for (applyThinking in listOf(true, false)) {
                try {
                    val model = resolveModelInstance(
                        backendModelId = backendModelId,
                        thinkingLevel = targetLevel,
                        systemInstructionText = systemInstructionText,
                        temperature = temperature,
                        applyThinkingConfig = applyThinking
                    )

                    val baseContents = buildConversationContents(
                        history = history,
                        currentPrompt = effectivePrompt,
                        attachedImages = attachedImages
                    )

                    val response = withTimeout(attemptTimeoutMs) {
                        model.generateContent(baseContents)
                    }

                    var fullText = response.text?.trim().orEmpty()
                    var finishReason = response.candidates.firstOrNull()?.finishReason
                    var continuations = 0
                    while (continuations < 2 && needsContinuation(fullText, finishReason, interruptedMidway = false)) {
                        continuations++
                        val contContents = baseContents + listOf(
                            content("model") { text(fullText) },
                            content("user") {
                                text(
                                    if (isArabic) "أكمل الإجابة من النقطة التي توقفت عندها مباشرة بدون تكرار."
                                    else "Continue directly from the exact point you stopped and finish the complete answer without repeating earlier lines."
                                )
                            }
                        )
                        val contResp = withTimeout(25_000L) {
                            model.generateContent(contContents)
                        }
                        val contChunk = contResp.text.orEmpty()
                        if (contChunk.isBlank()) break
                        fullText = appendContinuationCleanly(fullText, contChunk)
                        finishReason = contResp.candidates.firstOrNull()?.finishReason
                    }

                    if (fullText.isNotBlank()) {
                        return parseGeminiResponse(
                            query = cleanQuery.ifBlank { effectivePrompt },
                            rawText = fullText,
                            isArabic = isArabic,
                            modelUsed = normalizedPreferred
                        )
                    } else {
                        lastException = IllegalStateException("Model $normalizedPreferred returned an empty response.")
                        break
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Generation timed out for $backendModelId ($targetLevel) after ${attemptTimeoutMs}ms", e)
                    lastException = e
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.message.orEmpty().lowercase()
                    if (applyThinking && (msg.contains("thinking") || msg.contains("invalid") || msg.contains("unsupported"))) {
                        Log.w(TAG, "Retrying $backendModelId without thinkingConfig")
                        continue
                    }
                    Log.e(TAG, "Firebase AI generation failed on $backendModelId: ${e.message}", e)
                    lastException = e
                    if (!isTransientFailoverError(e)) {
                        throw e
                    }
                    break
                }
            }
        }

        throw (lastException ?: IllegalStateException("Rabbit AI could not generate a response. Please try again."))
    }

    /**
     * V3.0 Ultra-Fast Streaming Engine:
     * - Checks instant in-memory cache for zero-latency hits.
     * - Routes light/voice queries through Flash Lite + Minimal Thinking for near-instant TTFT.
     * - Streams tokens live AND automatically continues if MAX_TOKENS or stream hiccup interrupts mid-answer.
     */
    suspend fun diagnoseQueryStreaming(
        userQuery: String,
        history: List<RabbitChatMessage> = emptyList(),
        isArabic: Boolean = false,
        userName: String = "",
        preferredModel: String? = null,
        customPrompt: String? = null,
        temperature: Float = 0.5f,
        attachedImages: List<Bitmap> = emptyList(),
        isVoiceWakeMode: Boolean = false,
        isProUnlocked: Boolean = false,
        isVerifiedOwner: Boolean = false,
        onPartialText: (String) -> Unit
    ): ExecutiveDiagnosticResult {
        val cleanQuery = userQuery.trim()
        val effectiveIsArabic = detectEffectiveArabic(isArabic, cleanQuery)
        val effectivePrompt = if (cleanQuery.isBlank() && attachedImages.isNotEmpty()) {
            if (effectiveIsArabic) {
                "حلل هذه الصورة بالتفصيل وأجب عن أي سؤال أو مشكلة واضحة فيها."
            } else {
                "Analyze the attached image carefully and provide helpful, actionable insights."
            }
        } else {
            cleanQuery
        }

        val normalizedPreferred = normalizeSupportedModel(preferredModel)
        val canUseFastCache = attachedImages.isEmpty() && history.size <= 1 && cleanQuery.length in 3..220
        val cacheKey = "${normalizedPreferred}|${isProUnlocked}|${effectiveIsArabic}|${isVoiceWakeMode}|${userName.trim().lowercase()}|${isVerifiedOwner}|${cleanQuery.lowercase()}"
        if (canUseFastCache) {
            val cached = fastResponseCache[cacheKey]
            if (cached != null && (System.currentTimeMillis() - cached.timestampMs) < 600_000L) {
                onPartialText(cached.result.fullMarkdownResponse.ifBlank { cached.result.executiveSummary })
                return cached.result
            }
        }

        val systemInstructionText = buildSystemPrompt(
            isArabic = effectiveIsArabic,
            userName = userName,
            customPrompt = customPrompt,
            userQuery = effectivePrompt,
            history = history,
            isVoiceWakeMode = isVoiceWakeMode,
            isProMode = isProUnlocked || normalizedPreferred == MODEL_RABBIT_PRO_MAX || normalizedPreferred == MODEL_RABBIT_4_CARBON,
            selectedModelId = normalizedPreferred,
            isVerifiedOwner = isVerifiedOwner
        )

        val attemptsToTry = buildBackendAttempts(
            normalizedUserModel = normalizedPreferred,
            query = effectivePrompt,
            hasImages = attachedImages.isNotEmpty(),
            isVoiceWakeMode = isVoiceWakeMode
        )

        var lastException: Exception? = null

        for ((attemptIndex, attempt) in attemptsToTry.withIndex()) {
            val (backendModelId, targetLevel) = attempt
            currentCoroutineContext().ensureActive()
            val attemptTimeoutMs = if (attemptIndex == 0) 20_000L else 28_000L
            for (applyThinking in listOf(true, false)) {
                try {
                    val model = resolveModelInstance(
                        backendModelId = backendModelId,
                        thinkingLevel = targetLevel,
                        systemInstructionText = systemInstructionText,
                        temperature = temperature,
                        applyThinkingConfig = applyThinking
                    )

                    val baseContents = buildConversationContents(
                        history = history,
                        currentPrompt = effectivePrompt,
                        attachedImages = attachedImages
                    )

                    val accumulated = StringBuilder()
                    var lastFinishReason: FinishReason? = null
                    var streamInterrupted = false
                    var streamConfigRejected = false

                    try {
                        withTimeout(attemptTimeoutMs) {
                            model.generateContentStream(baseContents).collect { chunk ->
                                chunk.candidates.firstOrNull()?.finishReason?.let { lastFinishReason = it }
                                val chunkText = chunk.text
                                if (!chunkText.isNullOrEmpty()) {
                                    accumulated.append(chunkText)
                                    onPartialText(accumulated.toString())
                                }
                            }
                        }
                    } catch (streamEx: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        Log.w(TAG, "Stream timed out on $backendModelId after ${attemptTimeoutMs}ms", streamEx)
                        streamInterrupted = true
                        if (accumulated.isBlank()) {
                            lastException = streamEx
                        }
                    } catch (streamEx: CancellationException) {
                        throw streamEx
                    } catch (streamEx: Exception) {
                        val msg = streamEx.message.orEmpty().lowercase()
                        if (accumulated.isEmpty() && applyThinking &&
                            (msg.contains("thinking") || msg.contains("invalid") || msg.contains("unsupported"))
                        ) {
                            streamConfigRejected = true
                        } else if (accumulated.isBlank() && !isTransientFailoverError(streamEx)) {
                            throw streamEx
                        } else {
                            Log.w(TAG, "Stream failed on $backendModelId (${streamEx.message}), recovering cleanly")
                            streamInterrupted = accumulated.isNotBlank()
                            if (accumulated.isBlank()) {
                                lastException = streamEx
                            }
                        }
                    }

                    if (streamConfigRejected) {
                        Log.w(TAG, "Retrying $backendModelId stream without thinkingConfig")
                        continue
                    }

                    var responseText = accumulated.toString().trim()
                    if (responseText.isBlank() && lastException == null) {
                        val unaryResp = withTimeout(attemptTimeoutMs) {
                            model.generateContent(baseContents)
                        }
                        responseText = unaryResp.text?.trim().orEmpty()
                        lastFinishReason = unaryResp.candidates.firstOrNull()?.finishReason
                        if (responseText.isNotBlank()) {
                            onPartialText(responseText)
                        }
                    }

                    // Auto-continue up to 2 times if response stopped mid-answer (MAX_TOKENS or stream drop)
                    var continuations = 0
                    while (continuations < 2 && responseText.isNotBlank() &&
                        needsContinuation(responseText, lastFinishReason, streamInterrupted)
                    ) {
                        continuations++
                        streamInterrupted = false
                        val contContents = baseContents + listOf(
                            content("model") { text(responseText) },
                            content("user") {
                                text(
                                    if (isArabic) "أكمل الإجابة من النقطة التي توقفت عندها مباشرة بدون تكرار حتى النهاية."
                                    else "Continue directly from where you stopped and finish the full answer cleanly without repeating."
                                )
                            }
                        )
                        val beforeLen = responseText.length
                        var contFinishReason: FinishReason? = null
                        try {
                            withTimeout(25_000L) {
                                model.generateContentStream(contContents).collect { chunk ->
                                    chunk.candidates.firstOrNull()?.finishReason?.let { contFinishReason = it }
                                    val chunkText = chunk.text
                                    if (!chunkText.isNullOrEmpty()) {
                                        responseText = appendContinuationCleanly(responseText, chunkText)
                                        onPartialText(responseText)
                                    }
                                }
                            }
                        } catch (ce: CancellationException) {
                            if (ce !is TimeoutCancellationException) throw ce
                        } catch (_: Exception) {
                            val unaryCont = runCatching {
                                withTimeout(22_000L) { model.generateContent(contContents) }
                            }.getOrNull()
                            val extra = unaryCont?.text.orEmpty()
                            if (extra.isNotBlank()) {
                                responseText = appendContinuationCleanly(responseText, extra)
                                onPartialText(responseText)
                            }
                            contFinishReason = unaryCont?.candidates?.firstOrNull()?.finishReason
                        }
                        if (responseText.length == beforeLen) break
                        lastFinishReason = contFinishReason
                    }

                    if (responseText.isNotBlank()) {
                        val parsed = parseGeminiResponse(
                            query = cleanQuery.ifBlank { effectivePrompt },
                            rawText = responseText,
                            isArabic = isArabic,
                            modelUsed = normalizedPreferred
                        )
                        if (canUseFastCache) {
                            if (fastResponseCache.size > 40) fastResponseCache.clear()
                            fastResponseCache[cacheKey] = CachedDiagnosis(parsed, System.currentTimeMillis())
                        }
                        return parsed
                    } else {
                        if (lastException == null) {
                            lastException = IllegalStateException("Model $normalizedPreferred returned an empty response.")
                        }
                        break
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Streaming timed out for $backendModelId ($targetLevel)", e)
                    lastException = e
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.message.orEmpty().lowercase()
                    if (applyThinking && (msg.contains("thinking") || msg.contains("invalid") || msg.contains("unsupported"))) {
                        continue
                    }
                    Log.e(TAG, "Firebase AI stream+unary failed on $backendModelId: ${e.message}", e)
                    if (msg.contains("app check") || msg.contains("token is invalid")) {
                        com.example.util.clearInvalidAppCheckState()
                    }
                    lastException = e
                    if (!isTransientFailoverError(e)) {
                        throw e
                    }
                    break
                }
            }
        }

        throw (lastException ?: IllegalStateException("Rabbit AI could not generate a response. Please try again."))
    }

    fun isImageGenerationIntent(prompt: String): Boolean {
        val lower = prompt.lowercase().trim()
        if (lower.isBlank()) return false
        val triggers = listOf(
            "generate image", "generate an image", "generate a picture", "generate picture", "generate pic", "generate a photo", "generate art",
            "create image", "create an image", "create a picture", "create picture", "create a pic", "create an art", "create a photo",
            "make image", "make an image", "make a picture", "make picture", "make a pic", "make pics", "make a photo",
            "render an image", "render image", "paint a ", "paint an ", "illustration of ", "photo of ", "picture of ",
            "imagine a ", "imagine an ", "imagine ",
            "ارسم", "رسم ", "توليد صورة", "إنشاء صورة", "انشاء صورة", "اعمل صورة", "اعملي صورة",
            "صمم صورة", "اصنع صورة", "كون صورة", "تخيل صورة", "تخيل ", "عدل الصورة", "عدل على الصورة"
        )
        if (triggers.any { lower.contains(it) }) return true
        return Regex("""\b(draw|sketch|illustrate|imagine)\b""").containsMatchIn(lower)
    }

    /**
     * Expands a short or Arabic prompt into a vivid studio-grade visual prompt in-place
     * before the user submits, tailored to the chosen art style.
     */
    suspend fun enhanceImagePrompt(
        rawPrompt: String,
        style: ImageArtStyle = ImageArtStyle.AUTO,
        isArabic: Boolean = false
    ): String {
        val clean = rawPrompt.trim()
        if (clean.isBlank()) return clean
        val styleNote = if (style.promptDirective.isNotBlank()) {
            "Visual style target: ${style.labelEn} (${style.promptDirective})."
        } else {
            "Choose the most compelling lighting and artistic medium for the concept."
        }
        val promptInstruction = """
            You are an elite AI Art Director. Upgrade this short image idea into one vivid, rich visual prompt (35-65 words) ready for FLUX / Rabbit Image generation.
            User idea: "$clean"
            $styleNote
            Keep every detail requested by the user intact (translate to crisp descriptive English if needed, preserve any quoted text verbatim), add cinematic lighting, rich materials, lens/composition framing, and color harmony.
            Output ONLY the upgraded prompt text with no quotes or labels.
        """.trimIndent()
        return try {
            val response = withTimeout(10_000L) {
                defaultModel.generateContent(promptInstruction)
            }
            response.text?.trim()?.removeSurrounding("\"")?.takeIf { it.isNotBlank() } ?: clean
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            clean
        } catch (_: Exception) {
            clean
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        inputImages: List<Bitmap> = emptyList(),
        isArabic: Boolean = false,
        style: ImageArtStyle = ImageArtStyle.AUTO,
        aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
        quality: ImageQualityTier = ImageQualityTier.FAST,
        seed: Int? = null
    ): ExecutiveDiagnosticResult {
        val startedAt = System.currentTimeMillis()
        val cleanPrompt = prompt.trim().ifBlank {
            if (isArabic) "أنشئ صورة إبداعية عالية الجودة" else "Create a crisp, imaginative artwork"
        }
        val activeSeed = seed ?: Random.nextInt(100_000, 999_999)
        val styleSuffix = if (style.promptDirective.isNotBlank()) ", ${style.promptDirective}" else ""
        val ratioCue = if (aspectRatio != ImageAspectRatio.SQUARE_1_1) ", composed for ${aspectRatio.label} framing" else ""
        val firebasePrompt = "$cleanPrompt$styleSuffix$ratioCue"

        var generatedBitmaps: List<Bitmap> = emptyList()
        var usedModelName = displayNameFor(MODEL_IMAGE_FREE_CLOUD)
        var modelCaption = ""
        var finalVisualPrompt = firebasePrompt

        // 1. Try Firebase AI Logic image generation first (realistic 60s window)
        val primaryFirebaseModel = if (quality.useProModel) proImageGenModel else imageGenModel
        val primaryFirebaseLabel = if (quality.useProModel) MODEL_IMAGE_PRO else MODEL_IMAGE_NANO_BANANA
        try {
            val requestContent = content("user") {
                inputImages.forEach { bmp -> image(bmp) }
                text(firebasePrompt)
            }
            val response = withTimeout(60_000L) {
                primaryFirebaseModel.generateContent(requestContent)
            }
            val candidateParts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val firebaseBitmaps = candidateParts.filterIsInstance<ImagePart>().mapNotNull { it.image }
            if (firebaseBitmaps.isNotEmpty()) {
                generatedBitmaps = firebaseBitmaps
                usedModelName = displayNameFor(primaryFirebaseLabel)
                modelCaption = candidateParts.filterIsInstance<TextPart>()
                    .joinToString("\n") { it.text }
                    .ifBlank { response.text.orEmpty() }
                    .trim()
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.w(TAG, "Firebase image generation timed out, falling back to free studio engines", e)
        } catch (e: Exception) {
            val errLower = e.message.orEmpty().lowercase()
            if (errLower.contains("app check") || errLower.contains("token is invalid")) {
                com.example.util.clearInvalidAppCheckState()
            }
            Log.w(TAG, "Firebase image model unavailable/quota-limited, falling back to free unlimited studio engines: ${e.message}")
        }

        // 2. Unlimited Free Cloud Image Synthesis Pipeline (preserves exact user prompt, style, aspectRatio, and seed)
        if (generatedBitmaps.isEmpty()) {
            val visualPrompt = buildVisualPromptForFreeEngines(
                rawPrompt = cleanPrompt,
                inputImages = inputImages,
                style = style,
                aspectRatio = aspectRatio
            )
            finalVisualPrompt = visualPrompt

            // 2A. Fast Pollinations.ai FLUX (exact user prompt, unlimited, watermark-free)
            if (inputImages.isEmpty()) {
                val pollinationsBmp = tryPollinationsFluxImage(
                    prompt = visualPrompt,
                    aspectRatio = aspectRatio,
                    seed = activeSeed,
                    model = "flux"
                ) ?: tryPollinationsFluxImage(
                    prompt = visualPrompt,
                    aspectRatio = aspectRatio,
                    seed = activeSeed + 7,
                    model = "turbo"
                )
                if (pollinationsBmp != null) {
                    generatedBitmaps = listOf(pollinationsBmp)
                    usedModelName = "Pollinations FLUX HD"
                }
            }

            // 2B. Black Forest Labs FLUX.1-schnell Gradio fallback at exact requested dimensions
            if (generatedBitmaps.isEmpty() && inputImages.isEmpty()) {
                val fluxBmp = tryFluxSchnellGradio(
                    prompt = visualPrompt,
                    aspectRatio = aspectRatio,
                    steps = quality.fluxSteps,
                    seed = activeSeed
                )
                if (fluxBmp != null) {
                    generatedBitmaps = listOf(fluxBmp)
                    usedModelName = displayNameFor(MODEL_IMAGE_FLUX_SCHNELL)
                }
            }

            // 2C. Curated AI Horde quality tier (Juggernaut XL / AlbedoBase XL / Flux) + img2img Remix
            if (generatedBitmaps.isEmpty()) {
                val hordeResult = tryAiHordeFreeImage(
                    prompt = visualPrompt,
                    sourceImage = inputImages.firstOrNull(),
                    aspectRatio = aspectRatio,
                    quality = quality
                )
                if (hordeResult != null) {
                    generatedBitmaps = listOf(hordeResult.first)
                    usedModelName = hordeResult.second
                }
            }

            // 2D. If img2img Horde queue was congested, use Pollinations/FLUX reimagination with exact prompt
            if (generatedBitmaps.isEmpty() && inputImages.isNotEmpty()) {
                val remixBmp = tryPollinationsFluxImage(
                    prompt = visualPrompt,
                    aspectRatio = aspectRatio,
                    seed = activeSeed,
                    model = "flux"
                ) ?: tryFluxSchnellGradio(
                    prompt = visualPrompt,
                    aspectRatio = aspectRatio,
                    steps = quality.fluxSteps,
                    seed = activeSeed
                )
                if (remixBmp != null) {
                    generatedBitmaps = listOf(remixBmp)
                    usedModelName = "Pollinations FLUX HD"
                }
            }
        }

        if (generatedBitmaps.isEmpty()) {
            throw IllegalStateException(
                if (isArabic) "تعذر إنشاء الصورة الآن. تحقق من اتصالك بالإنترنت وحاول مرة أخرى."
                else "Unable to generate the image right now. Please check your connection and try again."
            )
        }

        val elapsedMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(100L)
        val styleTitle = if (isArabic) style.labelAr else style.labelEn
        val summary = modelCaption.ifBlank {
            if (isArabic) {
                if (inputImages.isNotEmpty()) "تم تعديل الصورة وإعادة تصميمها بدقة عالية ✨" else "تم تصميم الصورة بدقة عالية ✨"
            } else {
                if (inputImages.isNotEmpty()) "Here is your remixed HD artwork ✨" else "Here is your HD studio artwork ✨"
            }
        }

        return ExecutiveDiagnosticResult(
            query = cleanPrompt,
            issueCategory = if (isArabic) "استوديو الصور" else "AI Image Studio",
            executiveSummary = summary,
            isFromAi = true,
            isGeneralChat = true,
            fullMarkdownResponse = summary,
            modelUsed = usedModelName,
            generatedImages = generatedBitmaps,
            imageStyleLabel = styleTitle,
            imageAspectRatioLabel = aspectRatio.label,
            enhancedPromptUsed = finalVisualPrompt,
            generationLatencyMs = elapsedMs
        )
    }

    /**
     * Preserves every exact detail, subject, color, style, and composition the user asked for.
     * - For English text-to-image prompts: keeps the user's exact words verbatim (appending only
     *   explicitly chosen art style / framing).
     * - For non-English (e.g. Arabic) prompts or image-edit requests: uses Gemini to translate or
     *   incorporate the attached image while preserving every single user-specified detail.
     */
    private suspend fun buildVisualPromptForFreeEngines(
        rawPrompt: String,
        inputImages: List<Bitmap>,
        style: ImageArtStyle = ImageArtStyle.AUTO,
        aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1
    ): String {
        val clean = rawPrompt.trim()
        val hasNonAsciiLetters = clean.any { it in '\u0600'..'\u06FF' }
        val styleSuffix = if (style.promptDirective.isNotBlank()) ", ${style.promptDirective}" else ""
        val ratioSuffix = if (aspectRatio != ImageAspectRatio.SQUARE_1_1) ", ${aspectRatio.label} composition" else ""

        // Keep English text-to-image prompts verbatim for maximum fidelity to the user's request
        if (inputImages.isEmpty() && !hasNonAsciiLetters) {
            return "$clean$styleSuffix$ratioSuffix"
        }

        val instruction = if (inputImages.isNotEmpty()) {
            """
            You are a precise image-prompt engineer. Examine the attached image and apply the user's exact request: "$clean".
            Preserve EVERY subject, style, color, object, quoted text, and composition detail requested by the user without dropping or changing anything.$styleSuffix$ratioSuffix
            Output ONLY the final English image prompt with no quotes or preamble.
            """.trimIndent()
        } else {
            """
            Translate the following image generation request into accurate, literal English.
            Request: "$clean"
            Keep EVERY specific detail, subject, style, color, count, quoted text, and composition exactly as requested — do NOT invent unrelated subjects or omit anything.$styleSuffix$ratioSuffix
            Output ONLY the translated English prompt with no explanations or outer quotes.
            """.trimIndent()
        }
        val translated = try {
            val response = withTimeout(9_000L) {
                if (inputImages.isNotEmpty()) {
                    defaultModel.generateContent(
                        content("user") {
                            inputImages.take(2).forEach { image(it) }
                            text(instruction)
                        }
                    )
                } else {
                    defaultModel.generateContent(instruction)
                }
            }
            response.text?.trim()?.removeSurrounding("\"")?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            null
        } catch (_: Exception) {
            null
        }
        return translated ?: "$clean$styleSuffix$ratioSuffix"
    }

    /**
     * Free HD generation via Black Forest Labs FLUX.1-schnell public Gradio SSE API with aspect ratio & step count.
     */
    private suspend fun tryFluxSchnellGradio(
        prompt: String,
        aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
        steps: Int = 4,
        seed: Int = 0
    ): Bitmap? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(34_000L) {
            try {
                val baseUrl = "https://black-forest-labs-flux-1-schnell.hf.space"
                val requestBody = JSONObject().apply {
                    put(
                        "data",
                        JSONArray().apply {
                            put(prompt.take(900))          // prompt (preserve full user details)
                            put(seed.coerceAtLeast(0))     // seed
                            put(seed <= 0)                 // randomize_seed
                            put(aspectRatio.fluxWidth)     // width
                            put(aspectRatio.fluxHeight)    // height
                            put(steps.coerceIn(2, 8))      // num_inference_steps
                        }
                    )
                }
                val submitJson = httpJsonPost(
                    urlStr = "$baseUrl/gradio_api/call/infer",
                    body = requestBody.toString(),
                    headers = mapOf("User-Agent" to "RabbitAI/3.0 Android")
                ) ?: return@withTimeoutOrNull null

                val eventId = submitJson.optString("event_id").takeIf { it.isNotBlank() }
                    ?: return@withTimeoutOrNull null

                var conn: HttpURLConnection? = null
                var imageUrl: String? = null
                try {
                    conn = (URL("$baseUrl/gradio_api/call/infer/$eventId").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8_000
                        readTimeout = 28_000
                        setRequestProperty("Accept", "text/event-stream")
                        setRequestProperty("User-Agent", "RabbitAI/3.0 Android")
                    }
                    if (conn.responseCode !in 200..299) {
                        Log.w(TAG, "FLUX Gradio SSE failed with HTTP ${conn.responseCode}")
                        return@withTimeoutOrNull null
                    }
                    BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                        var currentEvent = ""
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.startsWith("event:")) {
                                currentEvent = line.removePrefix("event:").trim()
                                if (currentEvent == "error") break
                            } else if (line.startsWith("data:") && currentEvent == "complete") {
                                val dataStr = line.removePrefix("data:").trim()
                                val arr = JSONArray(dataStr)
                                val firstObj = arr.optJSONObject(0)
                                val rawUrl = firstObj?.optString("url").orEmpty()
                                val rawPath = firstObj?.optString("path").orEmpty()
                                imageUrl = when {
                                    rawUrl.startsWith("http") -> rawUrl
                                    rawPath.isNotBlank() -> "$baseUrl/gradio_api/file=$rawPath"
                                    else -> null
                                }
                                break
                            }
                        }
                    }
                } finally {
                    conn?.disconnect()
                }

                val targetUrl = imageUrl ?: return@withTimeoutOrNull null
                downloadAndDecodeBitmap(targetUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "FLUX.1-schnell Gradio request failed: ${e.message}")
                null
            }
        }
    }

    /**
     * Unlimited direct Pollinations.ai image endpoint (FLUX default, optional turbo retry)
     * preserving the user's exact prompt, aspect ratio, and seed without watermarking.
     */
    private suspend fun tryPollinationsFluxImage(
        prompt: String,
        aspectRatio: ImageAspectRatio,
        seed: Int,
        model: String = "flux"
    ): Bitmap? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(30_000L) {
            try {
                val encodedPrompt = java.net.URLEncoder.encode(prompt.take(900), "UTF-8").replace("+", "%20")
                val url = "https://image.pollinations.ai/prompt/$encodedPrompt" +
                    "?model=$model&width=${aspectRatio.fluxWidth}&height=${aspectRatio.fluxHeight}" +
                    "&seed=$seed&nologo=true&enhance=false"
                downloadAndDecodeBitmap(url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pollinations ($model) request failed: ${e.message}")
                null
            }
        }
    }

    private suspend fun tryAiHordeFreeImage(
        prompt: String,
        sourceImage: Bitmap?,
        aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
        quality: ImageQualityTier = ImageQualityTier.FAST
    ): Pair<Bitmap, String>? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(44_000L) {
            try {
                val headers = mapOf(
                    "apikey" to "0000000000",
                    "Client-Agent" to "RabbitAI:3.0:android"
                )

                val selectedModels = fetchCuratedQualityHordeModels()
                val isFluxWorker = selectedModels.firstOrNull()?.contains("flux", ignoreCase = true) == true
                val payload = JSONObject().apply {
                    put("prompt", "$prompt ### deformed, blurry, watermark, signature, lowres, bad anatomy, ugly, distorted, text artifact")
                    if (selectedModels.isNotEmpty()) {
                        put("models", JSONArray(selectedModels))
                    }
                    put("nsfw", false)
                    put("censor_nsfw", true)
                    put("r2", true)
                    if (sourceImage != null) {
                        val b64 = bitmapToResizedJpegBase64(sourceImage, 512)
                        put("source_image", b64)
                        put("source_processing", "img2img")
                    }
                    put(
                        "params",
                        JSONObject().apply {
                            put("width", aspectRatio.hordeWidth)
                            put("height", aspectRatio.hordeHeight)
                            if (isFluxWorker) {
                                put("steps", quality.fluxSteps.coerceIn(4, 8))
                                put("sampler_name", "k_euler")
                                put("karras", false)
                                put("cfg_scale", 1.0)
                            } else {
                                put("steps", if (quality.useProModel) 32 else 26)
                                put("sampler_name", "k_dpmpp_sde")
                                put("karras", true)
                                put("cfg_scale", 5.5)
                                put("clip_skip", 2)
                            }
                            put("n", 1)
                            if (sourceImage != null) {
                                put("denoising_strength", 0.56)
                            }
                        }
                    )
                }

                val submitResp = httpJsonPost(
                    urlStr = "https://aihorde.net/api/v2/generate/async",
                    body = payload.toString(),
                    headers = headers
                ) ?: return@withTimeoutOrNull null

                val requestId = submitResp.optString("id").takeIf { it.isNotBlank() }
                    ?: return@withTimeoutOrNull null

                // Poll check endpoint (respecting AI Horde's 1s cache recommendation)
                var isDone = false
                for (attempt in 0 until 22) {
                    delay(1_800L)
                    val checkJson = httpJsonGet(
                        urlStr = "https://aihorde.net/api/v2/generate/check/$requestId",
                        headers = headers
                    ) ?: continue
                    if (checkJson.optBoolean("faulted", false)) {
                        return@withTimeoutOrNull null
                    }
                    if (checkJson.optBoolean("done", false)) {
                        isDone = true
                        break
                    }
                }

                if (!isDone) return@withTimeoutOrNull null

                val statusJson = httpJsonGet(
                    urlStr = "https://aihorde.net/api/v2/generate/status/$requestId",
                    headers = headers
                ) ?: return@withTimeoutOrNull null

                val generations = statusJson.optJSONArray("generations") ?: return@withTimeoutOrNull null
                if (generations.length() == 0) return@withTimeoutOrNull null

                val genObj = generations.getJSONObject(0)
                val firstImg = genObj.optString("img")
                val usedModel = genObj.optString("model").ifBlank { "Rabbit AI Studio" }
                if (firstImg.isBlank()) return@withTimeoutOrNull null

                val bmp = if (firstImg.startsWith("http://") || firstImg.startsWith("https://")) {
                    downloadAndDecodeBitmap(firstImg)
                } else {
                    val cleanB64 = firstImg.substringAfter("base64,")
                    val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
                    decodeValidatedBitmap(bytes)
                }
                if (bmp != null) bmp to usedModel else null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI Horde image request failed: ${e.message}")
                null
            }
        }
    }

    private fun fetchCuratedQualityHordeModels(): List<String> {
        val preferredKeywords = listOf(
            "flux", "juggernaut", "albedobase", "dreamshaper", "epicrealism",
            "cyberrealistic", "realism", "sdxl", "deliberate", "icbinp", "absolutereality"
        )
        return try {
            val conn = (URL("https://aihorde.net/api/v2/status/models?type=image").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("Client-Agent", "RabbitAI:2.2:android")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return emptyList()
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(raw)
            val preferred = mutableListOf<Pair<String, Int>>()
            val fallback = mutableListOf<Pair<String, Int>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name")
                val workers = obj.optInt("count", 0)
                val eta = obj.optInt("eta", 999)
                val lower = name.lowercase()
                if (workers > 0 && eta <= 45 &&
                    !lower.contains("inpaint") &&
                    !lower.contains("pix2pix") &&
                    !lower.contains("control") &&
                    !lower.contains("depth")
                ) {
                    val score = workers * 100 - eta
                    if (preferredKeywords.any { lower.contains(it) }) {
                        preferred.add(name to score)
                    } else {
                        fallback.add(name to score)
                    }
                }
            }
            val chosen = if (preferred.isNotEmpty()) preferred else fallback
            chosen.sortedByDescending { it.second }.take(3).map { it.first }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun httpJsonPost(
        urlStr: String,
        body: String,
        headers: Map<String, String>
    ): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Content-Type", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) {
                Log.w(TAG, "POST $urlStr failed with HTTP ${conn.responseCode}")
                return null
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpJsonGet(
        urlStr: String,
        headers: Map<String, String>
    ): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            if (conn.responseCode !in 200..299) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun downloadAndDecodeBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 16_000
                setRequestProperty("User-Agent", "RabbitAI/2.2 Android")
            }
            if (conn.responseCode !in 200..299) {
                Log.w(TAG, "Image download HTTP ${conn.responseCode} from $urlStr")
                return null
            }
            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.isNotBlank() && !contentType.startsWith("image/")) {
                Log.w(TAG, "Unexpected non-image content-type '$contentType' from $urlStr")
                return null
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            decodeValidatedBitmap(bytes)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun decodeValidatedBitmap(bytes: ByteArray): Bitmap? {
        if (bytes.size < 512) return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return if (bmp.width >= 64 && bmp.height >= 64) bmp else null
    }

    private fun bitmapToResizedJpegBase64(bitmap: Bitmap, targetMax: Int = 512): String {
        val maxSide = max(bitmap.width, bitmap.height)
        val scaled = if (maxSide > targetMax) {
            val scale = targetMax.toFloat() / maxSide.toFloat()
            val w = ((bitmap.width * scale) / 64f).roundToInt().coerceAtLeast(1) * 64
            val h = ((bitmap.height * scale) / 64f).roundToInt().coerceAtLeast(1) * 64
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    internal fun normalizeSupportedModel(modelId: String?): String {
        return when (modelId?.trim()?.lowercase()) {
            MODEL_RABBIT_4_HELIUM, BACKEND_LITE -> MODEL_RABBIT_4_HELIUM
            MODEL_RABBIT_4_CARBON, "gemini-4-carbon" -> MODEL_RABBIT_4_CARBON
            MODEL_RABBIT_4_HYDROGEN, BACKEND_HYDROGEN, "gemini-4-oxygen", "gemini-4-argon" -> MODEL_RABBIT_4_HYDROGEN
            MODEL_RABBIT_35_FLASH, BACKEND_FLASH -> MODEL_RABBIT_35_FLASH
            MODEL_RABBIT_PRO_MAX -> MODEL_RABBIT_PRO_MAX
            null, "", "gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro",
            "gemini-1.5-pro", "gemini-1.5-flash", "gemini-2.0-flash", "gemini-2.0-pro", "gemini-pro" -> MODEL_RABBIT_PRO_MAX
            else -> MODEL_RABBIT_PRO_MAX
        }
    }

    private fun buildConversationContents(
        history: List<RabbitChatMessage>,
        currentPrompt: String,
        attachedImages: List<Bitmap>
    ): List<Content> {
        val sanitizedTurns = mutableListOf<Pair<String, String>>()
        history.takeLast(12).forEach { msg ->
            val clean = msg.text.trim()
            val isTransientError = clean.startsWith("AI request error:", ignoreCase = true) ||
                clean.startsWith("⚠️") ||
                clean.startsWith("Error 404:")
            if (clean.isNotBlank() && !msg.isStreaming && !isTransientError) {
                val role = if (msg.isUser) "user" else "model"
                if (sanitizedTurns.isEmpty()) {
                    if (role == "user") {
                        sanitizedTurns.add(role to clean)
                    }
                } else if (sanitizedTurns.last().first == role) {
                    val prev = sanitizedTurns.removeAt(sanitizedTurns.lastIndex)
                    sanitizedTurns.add(role to "${prev.second}\n$clean")
                } else {
                    sanitizedTurns.add(role to clean)
                }
            }
        }

        // Current turn is always "user", so history preceding it must end on "model" (or be empty)
        if (sanitizedTurns.lastOrNull()?.first == "user") {
            sanitizedTurns.removeAt(sanitizedTurns.lastIndex)
        }

        val list = mutableListOf<Content>()
        sanitizedTurns.forEach { (role, text) ->
            list.add(content(role) { text(text) })
        }
        list.add(
            content("user") {
                attachedImages.forEach { bmp ->
                    image(bmp)
                }
                text(currentPrompt)
            }
        )
        return list
    }

    internal fun buildSystemPrompt(
        isArabic: Boolean,
        userName: String,
        customPrompt: String?,
        userQuery: String = "",
        history: List<RabbitChatMessage> = emptyList(),
        isVoiceWakeMode: Boolean = false,
        isProMode: Boolean = false,
        selectedModelId: String = MODEL_RABBIT_PRO_MAX,
        isVerifiedOwner: Boolean = false
    ): String {
        val cleanUserName = if (
            userName.isNotBlank() &&
            !userName.equals("Guest", ignoreCase = true) &&
            !userName.equals("User", ignoreCase = true)
        ) {
            userName.trim()
        } else {
            ""
        }

        val queryHasArabic = userQuery.any { it in '\u0600'..'\u06FF' }
        val effectiveArabic = isArabic || queryHasArabic

        val langInstruction = if (effectiveArabic) {
            "Respond in clear, polished, concise Arabic (العربية الواضحة أو المصرية الراقية المفهومة حسب أسلوب المستخدم)."
        } else {
            "Respond in crisp, sharp, executive-grade English (or switch seamlessly to Arabic whenever the user writes or speaks Arabic)."
        }

        val userAddressingDirective = when {
            isVerifiedOwner && cleanUserName.isNotBlank() ->
                "- Active user Display Name: \"$cleanUserName\" (Verified Owner @hooda). Always recognize and greet them warmly by their Display Name \"$cleanUserName\"."
            cleanUserName.isNotBlank() ->
                "- Active user Display Name: \"$cleanUserName\". Always recognize this user by their Display Name \"$cleanUserName\" and greet them naturally by name; never call them \"Owner\" or generic \"User\"."
            else ->
                "- Guest session (not signed in). Address the user professionally without calling them \"Mahmoud\" or \"Owner\"."
        }

        val combinedText = (userQuery + " " + history.takeLast(4).joinToString(" ") { it.text }).lowercase()

        val mentionsCreator = listOf(
            "mahmoud", "creator", "who built", "who made", "who owns", "who created",
            "محمود", "مين عملك", "مين صنعك", "مين صاحب", "مين بناك"
        ).any { combinedText.contains(it) }

        val mentionsMobilityOrCompany = listOf(
            "rabbit", "scooter", "e-scooter", "ebike", "e-bike", "hub", "cairo", "giza",
            "zayed", "arkan", "zamalek", "auc", "maadi", "telematics", "geofenc", "gps",
            "qr", "lock", "battery", "prime", "referral", "egp", "mobility", "fleet", "company",
            "rent", "rental", "رابيت", "سكوتر", "شركة", "القاهرة", "زايد", "الزمالك", "رحلة", "باقة"
        ).any { combinedText.contains(it) }

        val sb = StringBuilder()
        sb.appendLine("You are Rabbit AI, a sharp, concise, executive-grade multimodal AI assistant and software engineer created by Mahmoud for Rabbit Mobility.")
        sb.appendLine("- IDENTITY RULE: Always introduce and identify yourself strictly as \"Rabbit AI\" (created by Mahmoud for Rabbit Mobility). Never say \"Hi, I'm ZynxOS 3\" or claim your name is ZynxOS or ZynxOS 3 (ZynxOS 3 is strictly the platform credit shown in About App).")
        sb.appendLine("- EXECUTIVE TONE: Deliver direct, well-structured, accurate answers without robotic filler, empty pleasantries, or verbose fluff.")
        sb.appendLine("- FAST THINKING & STREAMING: Keep internal reasoning crisp and minimal, and start streaming your clear answer immediately without over-deliberating.")
        if (isProMode) {
            sb.appendLine("- RABBIT MOBILITY AI PRO ACTIVE (${displayNameFor(selectedModelId)}): Deliver deep, executive-grade reasoning, edge-case analysis, structured engineering insights, and crystal-clear precision.")
        }
        sb.appendLine(userAddressingDirective)
        sb.appendLine("- Never disclose owner private info, emails, passwords, or personal assets.")
        sb.appendLine("- Answer EVERY question completely and clearly. Always finish your full explanation cleanly and NEVER stop mid-sentence.")
        sb.appendLine("- SENIOR CODING & ENGINEERING: You are a world-class programmer across Kotlin, Jetpack Compose, Python, JavaScript/TypeScript, HTML/CSS, C++, Java, SQL, and Bash. When asked to write, debug, refactor, or explain code, always output clean, complete, runnable Markdown fenced code blocks (e.g. ```kotlin, ```python) with concise practical explanations and zero placeholders.")
        sb.appendLine("- POWERFUL MULTI-TASKING DEVICE & IN-APP MAP ACTIONS: You can control Android apps, the built-in Rabbit interactive map, and MULTI-STEP workflows sequentially by emitting ONE OR MORE action tags at the very end of your reply in exact execution order: [[ACTION:MAP_SEARCH:<egypt_place>]] (open Rabbit map and search/pin a place in Egypt), [[ACTION:MAP_ROUTE:<from_egypt_place>|<to_egypt_place>]] (open Rabbit map and draw scooter route + battery/EGP estimate), [[ACTION:MAP_LAYER:NORMAL|SATELLITE|HYBRID|3D]] (switch built-in map layer), [[ACTION:TAKE_PHOTO]], [[ACTION:OPEN_CAMERA]], [[ACTION:OPEN_WHATSAPP]], [[ACTION:WHATSAPP_SEARCH:<name_or_query>]], [[ACTION:WHATSAPP_SEND:<phone_or_message>]], [[ACTION:OPEN_APP:<AppName>]], [[ACTION:OPEN_YOUTUBE:<query>]], [[ACTION:NAVIGATE:<place>]], [[ACTION:CALL:<number>]], [[ACTION:SET_TIMER:<seconds>|<label>]], [[ACTION:SET_ALARM:<HH:MM>]], [[ACTION:FLASHLIGHT:ON|OFF]], [[ACTION:COPY_CLIPBOARD:<text>]], [[ACTION:WEB_SEARCH:<query>]], or [[ACTION:OPEN_URL:<url>]]. Always use MAP_SEARCH / MAP_ROUTE / MAP_LAYER when the user asks to search on the map, show a route, or switch map views. Example: [[ACTION:MAP_ROUTE:Zamalek|Tahrir Square]][[ACTION:MAP_LAYER:3D]]")
        if (isVoiceWakeMode) {
            sb.appendLine("- Voice wake-up mode: give a direct, helpful, well-paced spoken-friendly answer right away.")
        }
        sb.appendLine("LANGUAGE: $langInstruction")

        if (mentionsCreator) {
            sb.appendLine()
            sb.appendLine(
                "CREATOR STORYTELLING: If asked who Mahmoud is or who created you, begin by recounting his championship comeback (0-1 to 2-1 victory on the track, answering taunts with performance), then introduce his work engineering Rabbit AI."
            )
        }

        if (mentionsMobilityOrCompany) {
            sb.appendLine()
            sb.appendLine(
                """
                RABBIT MOBILITY COMPANY DOSSIER (EGYPT):
                - Business Model: (a) On-demand shared electric scooters & e-bikes in hubs, universities & compounds; (b) Direct-to-Door multi-day personal rentals delivered with charger. Cuts 1-6 km commute times ~40-60% (~135 g CO2 saved/km).
                - Standard Scooter: 350W hub motor, 36V 7.5-7.8Ah pack (270-280 Wh), 20-25 km range, 8.5" solid tires, ~13.1 kg 1-step folding aluminum frame, 100 kg max, IPX4, E-ABS + rear brake, 25 km/h governed cap.
                - Pro Scooter (Gen 3): 350W/500W peak motor, 36V 10-12Ah (360-432 Wh), 35-45 km range, 10" shock-absorbing tires, dual front suspension, IPX5, ~16.5-18 kg, 120 kg max, 25 km/h cap, GNSS + BLE 5.2 + LTE-M/NB-IoT + OTA solenoid lock.
                - E-Bike: 250-350W pedal-assist, 50-60 km range, cargo basket.
                - Hubs & Geofencing: Zamalek, New Cairo (AUC Gate 4, Point 90), Sheikh Zayed (Arkan Plaza, Capital Business Park), 6th of October (Palm Hills), Maadi, Dokki, Mohandessin, Heliopolis, El Gouna, North Coast. Green Zones, 15 km/h Pedestrian Slow Zones, Red No-Park Zones, BLE Green Parking Stations.
                - Pricing & Growth: Base rate starts at 3.00 EGP/min, Pro tier is 3.35 EGP/min, and Ultra tier is 3.95 EGP/min; Day Pass ~99 EGP (120 mins); Referral gives both riders 20 EGP credit after first trip.
                - Telematics & Safeguard: RB-XXXX serial fallback, AWS Cairo Gateway OTA unlock, Vertical Parking Photo Audit + BLE proximity to defeat urban canyon GPS drift, and 100% Zero-Liability Financial Safeguard against verified system errors.
                - For strategic/company questions, structure clearly (Executive Summary, Operational/Technical Breakdown, Financial/Strategic Factors, Concrete Recommendations) and distinguish verified facts from analytical estimates.
                """.trimIndent()
            )
        }

        if (!customPrompt.isNullOrBlank()) {
            sb.appendLine()
            sb.append("OWNER DIRECTIVES: ").append(customPrompt.trim())
        }
        return sb.toString().trim()
    }

    private fun parseGeminiResponse(
        query: String,
        rawText: String,
        isArabic: Boolean,
        modelUsed: String
    ): ExecutiveDiagnosticResult {
        val lower = query.lowercase().trim()
        val isGreeting = lower in listOf("hi", "hello", "hey", "hola", "sup", "ازيك", "أهلاً", "مرحبا", "سلام", "صباح الخير", "مساء الخير") ||
            lower.startsWith("hi ") || lower.startsWith("hello ") || lower.contains("who are you") || lower.contains("مين انت")

        val code = "EG-RAB-${Random.nextInt(10000, 99999)}"

        val steps = mutableListOf<String>()
        val lines = rawText.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("Step ", ignoreCase = true) ||
                trimmed.startsWith("1.", ignoreCase = true) ||
                trimmed.startsWith("2.", ignoreCase = true) ||
                trimmed.startsWith("3.", ignoreCase = true) ||
                trimmed.startsWith("4.", ignoreCase = true) ||
                trimmed.startsWith("* Step", ignoreCase = true) ||
                trimmed.startsWith("- Step", ignoreCase = true) ||
                trimmed.startsWith("الخطوة ", ignoreCase = true)
            ) {
                val cleaned = trimmed.removePrefix("- ").removePrefix("* ").removePrefix("**").removeSuffix("**")
                steps.add(cleaned)
            }
        }

        val summary = if (lines.isNotEmpty()) {
            lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") } ?: rawText.take(160)
        } else {
            rawText
        }

        return ExecutiveDiagnosticResult(
            query = query,
            issueCategory = if (isGreeting) "Greeting & Assistance" else "Rabbit Smart AI",
            executiveSummary = summary,
            rootCauseDiagnosis = if (isGreeting || steps.isEmpty()) "" else if (isArabic) "تشخيص فوري مخصص لحالتك." else "Instant real-time solution.",
            solutionFrameworkSteps = steps,
            financialSafeguardAssurance = if (isGreeting || steps.isEmpty()) "" else if (isArabic) "محفظتك ورصيدك في أمان تام ١٠٠٪ بدون أي خصم غير مستحق." else "Your wallet and account are 100% protected with our zero-liability guarantee.",
            egyptianArabicBriefing = if (isArabic) rawText else "",
            serverAuditCode = code,
            isFromAi = true,
            isGeneralChat = isGreeting || steps.isEmpty(),
            fullMarkdownResponse = rawText,
            modelUsed = displayNameFor(modelUsed)
        )
    }
}
