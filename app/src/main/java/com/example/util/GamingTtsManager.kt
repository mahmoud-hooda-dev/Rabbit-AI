package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

enum class AiVoiceProfile(
    val id: String,
    val displayName: String,
    val arabicName: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val pitch: Float,
    val speechRate: Float,
    val preferredGender: String, // "female", "male", "neutral"
    val neuralVoiceName: String
) {
    AOEDE(
        id = "aoede",
        displayName = "Aoede",
        arabicName = "أويدي (Rabbit Live)",
        descriptionEn = "Warm, expressive, natural conversational voice",
        descriptionAr = "صوت بشري دافئ ومعبّر وطبيعي من Rabbit Live",
        pitch = 1.00f,
        speechRate = 1.08f,
        preferredGender = "female",
        neuralVoiceName = "Aoede"
    ),
    ZEPHYR(
        id = "zephyr",
        displayName = "Zephyr",
        arabicName = "زيفير (Rabbit Neural)",
        descriptionEn = "Bright, clear, upbeat conversational voice",
        descriptionAr = "صوت مشرق وواضح وحيوي من Rabbit AI",
        pitch = 1.02f,
        speechRate = 1.10f,
        preferredGender = "female",
        neuralVoiceName = "Zephyr"
    ),
    PUCK(
        id = "puck",
        displayName = "Puck",
        arabicName = "باك (Rabbit Neural)",
        descriptionEn = "Friendly, natural mid-range Rabbit voice",
        descriptionAr = "صوت ودود وطبيعي متوازن النبرة من Rabbit AI",
        pitch = 0.98f,
        speechRate = 1.08f,
        preferredGender = "male",
        neuralVoiceName = "Puck"
    ),
    CHARON(
        id = "charon",
        displayName = "Charon",
        arabicName = "شارون (Rabbit Neural)",
        descriptionEn = "Deep, calm, authoritative Rabbit voice",
        descriptionAr = "صوت عميق وهادئ وواثق من Rabbit AI",
        pitch = 0.95f,
        speechRate = 1.05f,
        preferredGender = "male",
        neuralVoiceName = "Charon"
    );

    companion object {
        val NOVA: AiVoiceProfile get() = AOEDE
        val ECHO: AiVoiceProfile get() = PUCK
        val SHIMMER: AiVoiceProfile get() = ZEPHYR
        val ONYX: AiVoiceProfile get() = CHARON

        fun fromId(id: String): AiVoiceProfile = when (id.trim().lowercase(Locale.ROOT)) {
            "aoede", "nova" -> AOEDE
            "zephyr", "shimmer" -> ZEPHYR
            "puck", "echo" -> PUCK
            "charon", "onyx", "kore" -> CHARON
            else -> AOEDE
        }
    }
}

/**
 * Dual-Tier Voice Engine for Rabbit AI:
 * 1. Primary (Online): Real Gemini Neural Audio synthesis (`gemini-3.1-flash-tts-preview`) using expressive
 *    prebuilt neural voices (Aoede, Zephyr, Puck, Charon), streamed sentence-by-sentence with lookahead
 *    pre-fetching and played cleanly via MediaPlayer at pitch = 1.0f with zero robotic distortion.
 * 2. Offline Fallback Only: Local Android TextToSpeech locked strictly to pitch = 1.0f and
 *    speechRate = 1.05f only when offline or on genuine network failure.
 */
class GamingTtsManager(context: Context) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "GamingTtsManager"
        const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
        const val OFFLINE_FALLBACK_PITCH = 1.0f
        const val OFFLINE_FALLBACK_SPEECH_RATE = 1.05f
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val ttsScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var activeSpeechJob: Job? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private val tempAudioFiles = mutableListOf<File>()
    private val neuralTtsModels = ConcurrentHashMap<String, GenerativeModel>()
    private val offlineUtteranceWaiters = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    private var liveSpeechChannel: Channel<String>? = null
    private var liveDispatchedOffset: Int = 0

    private var offlineTts: TextToSpeech? = try {
        val hasGoogleTts = try {
            appContext.packageManager.getPackageInfo("com.google.android.tts", 0)
            true
        } catch (_: Exception) {
            false
        }
        if (hasGoogleTts) {
            TextToSpeech(appContext, this, "com.google.android.tts")
        } else {
            TextToSpeech(appContext, this)
        }
    } catch (_: Exception) {
        try {
            TextToSpeech(appContext, this)
        } catch (fallbackErr: Exception) {
            Log.e(TAG, "Failed to construct fallback TextToSpeech: ${fallbackErr.message}")
            null
        }
    }

    private var isOfflineTtsInitialized = false
    private var currentIsArabic = false
    private var pendingRestoreProfile: AiVoiceProfile? = null
    private var pendingOfflineSpeechText: String? = null
    private var pendingOfflineSpeechUtteranceId: String = "rabbit_offline_speech"
    private var activeSpeechTextForRetry: String? = null
    private var offlineRetryAttempted = false
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _isSpeakingState = MutableStateFlow(false)
    val isSpeakingState: StateFlow<Boolean> = _isSpeakingState.asStateFlow()

    private val _activeVoiceName = MutableStateFlow("Aoede (Rabbit Neural)")
    val activeVoiceName: StateFlow<String> = _activeVoiceName.asStateFlow()

    var currentProfile: AiVoiceProfile = AiVoiceProfile.AOEDE
        private set

    var onSpeechCompleted: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isOfflineTtsInitialized = true
            configureOfflineAudioAttributes()
            setupBestOfflineFallbackVoice(isArabic = currentIsArabic)

            offlineTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeakingState.value = true
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        val waiter = offlineUtteranceWaiters.remove(utteranceId)
                        if (waiter != null) {
                            waiter.complete(Unit)
                            return
                        }
                    }
                    _isSpeakingState.value = false
                    activeSpeechTextForRetry = null
                    offlineRetryAttempted = false
                    abandonAudioFocus()
                    restorePreviewProfileIfNeeded()
                    onSpeechCompleted?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        val waiter = offlineUtteranceWaiters.remove(utteranceId)
                        if (waiter != null) {
                            waiter.complete(Unit)
                            return
                        }
                    }
                    handleOfflineUtteranceError()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId != null) {
                        val waiter = offlineUtteranceWaiters.remove(utteranceId)
                        if (waiter != null) {
                            waiter.complete(Unit)
                            return
                        }
                    }
                    Log.w(TAG, "Offline fallback TTS utterance error ($errorCode) on $utteranceId")
                    handleOfflineUtteranceError()
                }
            })

            val queued = pendingOfflineSpeechText
            val queuedId = pendingOfflineSpeechUtteranceId
            if (!queued.isNullOrBlank()) {
                pendingOfflineSpeechText = null
                speakWithOfflineFallback(queued, queuedId)
            }
        } else {
            Log.e(TAG, "Offline TextToSpeech initialization failed: $status")
            pendingOfflineSpeechText = null
            if (activeSpeechJob == null) {
                _isSpeakingState.value = false
            }
        }
    }

    private fun isInternetAvailable(): Boolean {
        return try {
            val cm = connectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun getNeuralTtsModel(neuralVoiceName: String): GenerativeModel {
        return neuralTtsModels.getOrPut(neuralVoiceName) {
            Firebase.ai.generativeModel(
                modelName = GEMINI_TTS_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = com.google.firebase.ai.type.Voice(neuralVoiceName)
                    )
                }
            )
        }
    }

    private fun handleOfflineUtteranceError() {
        val retryText = activeSpeechTextForRetry
        if (!offlineRetryAttempted && !retryText.isNullOrBlank() && isOfflineTtsInitialized && offlineTts != null) {
            offlineRetryAttempted = true
            try {
                val isArabicText = retryText.any { it in '\u0600'..'\u06FF' }
                val fallbackLocale = if (isArabicText) Locale.forLanguageTag("ar-EG") else Locale.US
                offlineTts?.setLanguage(fallbackLocale)
                offlineTts?.setPitch(OFFLINE_FALLBACK_PITCH)
                offlineTts?.setSpeechRate(OFFLINE_FALLBACK_SPEECH_RATE)
                val cleanSpeech = cleanMarkdownForHumanSpeech(retryText, isArabicText)
                if (cleanSpeech.isNotBlank()) {
                    offlineTts?.speak(cleanSpeech.take(3500), TextToSpeech.QUEUE_FLUSH, null, "rabbit_offline_retry")
                    return
                }
            } catch (e: Exception) {
                Log.w(TAG, "Offline TTS fallback retry failed: ${e.message}")
            }
        }
        _isSpeakingState.value = false
        activeSpeechTextForRetry = null
        abandonAudioFocus()
        restorePreviewProfileIfNeeded()
    }

    private fun configureOfflineAudioAttributes() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            offlineTts?.setAudioAttributes(attrs)
        } catch (e: Exception) {
            Log.w(TAG, "Could not apply AudioAttributes: ${e.message}")
        }
    }

    @Suppress("DEPRECATION")
    private fun requestSpeechAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                audioFocusRequest = focusReq
                am.requestAudioFocus(focusReq)
            } else {
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }

    private fun restorePreviewProfileIfNeeded() {
        val restore = pendingRestoreProfile ?: return
        pendingRestoreProfile = null
        currentProfile = restore
        _activeVoiceName.value = "${restore.displayName} (Rabbit Neural)"
        if (isOfflineTtsInitialized) {
            setupBestOfflineFallbackVoice(isArabic = currentIsArabic)
        }
    }

    fun setLanguageArabic(isArabic: Boolean) {
        currentIsArabic = isArabic
        if (isOfflineTtsInitialized) {
            setupBestOfflineFallbackVoice(isArabic = isArabic)
        }
    }

    fun setVoiceProfile(profile: AiVoiceProfile) {
        pendingRestoreProfile = null
        currentProfile = profile
        _activeVoiceName.value = "${profile.displayName} (Rabbit Neural)"
        if (isOfflineTtsInitialized) {
            setupBestOfflineFallbackVoice(isArabic = currentIsArabic)
        }
    }

    @Suppress("DEPRECATION")
    fun setupBestOfflineFallbackVoice(isArabic: Boolean) {
        currentIsArabic = isArabic
        if (!isOfflineTtsInitialized || offlineTts == null) return
        try {
            val targetLocale = if (isArabic) Locale.forLanguageTag("ar-EG") else Locale.US
            val result = offlineTts?.setLanguage(targetLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (isArabic) offlineTts?.setLanguage(Locale.forLanguageTag("ar"))
                else offlineTts?.setLanguage(Locale.US)
            }

            // Strictly lock fallback local TTS to natural zero-distortion cadence
            offlineTts?.setPitch(OFFLINE_FALLBACK_PITCH)
            offlineTts?.setSpeechRate(OFFLINE_FALLBACK_SPEECH_RATE)

            val availableVoices = try {
                offlineTts?.voices
            } catch (_: Exception) {
                null
            }
            if (!availableVoices.isNullOrEmpty()) {
                val candidateVoices = availableVoices.filter { voice ->
                    val langMatch = if (isArabic) {
                        voice.locale.language.startsWith("ar", ignoreCase = true)
                    } else {
                        voice.locale.language.startsWith("en", ignoreCase = true)
                    }
                    val features = voice.features.orEmpty()
                    val installed = !features.contains("notInstalled")
                    langMatch && installed
                }

                val highQualityPool = candidateVoices.filter { it.quality >= Voice.QUALITY_HIGH }
                val pool = if (highQualityPool.isNotEmpty()) highQualityPool else candidateVoices

                val genderPref = currentProfile.preferredGender
                val bestVoice = pool.maxByOrNull { voice ->
                    var score = 0
                    score += when {
                        voice.quality >= Voice.QUALITY_VERY_HIGH -> 1000
                        voice.quality >= Voice.QUALITY_HIGH -> 700
                        voice.quality >= Voice.QUALITY_NORMAL -> 240
                        else -> 40
                    }

                    val name = voice.name.lowercase()
                    if (name.contains("neural")) score += 620
                    if (name.contains("wavenet")) score += 580
                    if (name.contains("natural")) score += 520
                    if (name.contains("network")) score += 320
                    if (name.contains("studio")) score += 480
                    if (name.contains("google")) score += 260
                    if (!isArabic && voice.locale.country.equals("US", ignoreCase = true)) score += 180
                    if (isArabic && voice.locale.country.equals("EG", ignoreCase = true)) score += 220

                    when (genderPref) {
                        "female" -> {
                            if (name.contains("female") || name.contains("sfg") || name.contains("iob") ||
                                name.contains("tpf") || name.contains("sfb") || name.contains("wba") ||
                                name.contains("-a-") || name.contains("-c-") || name.contains("-e-") || name.contains("-f-")
                            ) {
                                score += 340
                            }
                        }
                        "male" -> {
                            if (name.contains("male") || name.contains("smb") || name.contains("iom") ||
                                name.contains("tpm") || name.contains("wbb") ||
                                name.contains("-b-") || name.contains("-d-") || name.contains("-g-")
                            ) {
                                score += 340
                            }
                        }
                        else -> score += 140
                    }
                    score
                }

                if (bestVoice != null) {
                    offlineTts?.setVoice(bestVoice)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error tuning offline fallback voice: ${e.message}")
        }
    }

    /**
     * Begins an instant live voice stream while Gemini tokens are still arriving.
     * As soon as sentence #1 finishes streaming, audio synthesis & playback begin immediately.
     */
    fun beginLiveSpeechStream(isArabic: Boolean) {
        stop()
        currentIsArabic = isArabic
        liveDispatchedOffset = 0
        val channel = Channel<String>(Channel.UNLIMITED)
        liveSpeechChannel = channel

        val profileSnapshot = currentProfile
        requestSpeechAudioFocus()

        activeSpeechJob = ttsScope.launch {
            var sentenceIndex = 0
            try {
                for (sentence in channel) {
                    if (!isActive) break
                    if (sentence.isBlank()) continue

                    val sentenceArabic = sentence.any { it in '\u0600'..'\u06FF' }
                    currentIsArabic = sentenceArabic

                    if (isInternetAvailable()) {
                        _activeVoiceName.value = "${profileSnapshot.displayName} (Rabbit Neural)"
                        _isSpeakingState.value = true
                        val model = getNeuralTtsModel(profileSnapshot.neuralVoiceName)
                        val timeout = if (sentenceIndex == 0) 12_000L else 15_000L
                        val audio = withContext(Dispatchers.IO) {
                            synthesizeSingleSentenceAudio(model, sentence, timeoutMs = timeout)
                        }
                        if (audio != null && audio.first.isNotEmpty()) {
                            playAudioBytesWithMediaPlayer(audio.first, audio.second)
                        } else {
                            // Genuine online synthesis failure for this sentence -> fallback offline for this chunk
                            speakSingleSentenceOfflineSuspend(sentence, isArabic = sentenceArabic, chunkIndex = sentenceIndex)
                        }
                    } else {
                        speakSingleSentenceOfflineSuspend(sentence, isArabic = sentenceArabic, chunkIndex = sentenceIndex)
                    }
                    sentenceIndex++
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Log.w(TAG, "Live speech stream worker stopped: ${e.message}")
            } finally {
                liveSpeechChannel = null
                _isSpeakingState.value = false
                abandonAudioFocus()
                restorePreviewProfileIfNeeded()
                onSpeechCompleted?.invoke()
            }
        }
    }

    fun onLivePartialText(accumulatedRawText: String) {
        val channel = liveSpeechChannel ?: return
        val stripped = accumulatedRawText
            .replace(Regex("""\[\[ACTION:[^\]]*(?:\]\]|$)"""), "")
        val (sentences, nextOffset) = extractCompletedSentencesForLiveTts(
            rawText = stripped,
            alreadySentOffset = liveDispatchedOffset,
            flushAll = false
        )
        liveDispatchedOffset = nextOffset
        sentences.forEach { rawSlice ->
            val sliceArabic = currentIsArabic || rawSlice.any { it in '\u0600'..'\u06FF' }
            val clean = cleanMarkdownForHumanSpeech(rawSlice, sliceArabic)
            if (clean.isNotBlank()) {
                channel.trySend(clean)
            }
        }
    }

    fun finishLiveSpeechStream(finalRawText: String) {
        val channel = liveSpeechChannel ?: return
        val stripped = finalRawText
            .replace(Regex("""\[\[ACTION:[^\]]*(?:\]\]|$)"""), "")
        val (remainingSentences, nextOffset) = extractCompletedSentencesForLiveTts(
            rawText = stripped,
            alreadySentOffset = liveDispatchedOffset,
            flushAll = true
        )
        liveDispatchedOffset = nextOffset
        remainingSentences.forEach { rawSlice ->
            val sliceArabic = currentIsArabic || rawSlice.any { it in '\u0600'..'\u06FF' }
            val clean = cleanMarkdownForHumanSpeech(rawSlice, sliceArabic)
            if (clean.isNotBlank()) {
                channel.trySend(clean)
            }
        }
        channel.close()
    }

    fun cancelLiveSpeechStream() {
        stop()
    }

    internal fun extractCompletedSentencesForLiveTts(
        rawText: String,
        alreadySentOffset: Int,
        flushAll: Boolean
    ): Pair<List<String>, Int> {
        if (alreadySentOffset >= rawText.length) return emptyList<String>() to alreadySentOffset

        // Avoid cutting mid-code-block while tokens inside ``` ... ``` are still streaming
        val safeEndIndex = if (!flushAll) {
            val fenceMatches = Regex("```").findAll(rawText).toList()
            if (fenceMatches.size % 2 != 0) {
                fenceMatches.last().range.first
            } else {
                rawText.length
            }
        } else {
            rawText.length
        }

        if (safeEndIndex <= alreadySentOffset) return emptyList<String>() to alreadySentOffset

        val result = mutableListOf<String>()
        var cursor = alreadySentOffset
        var i = alreadySentOffset
        while (i < safeEndIndex) {
            val ch = rawText[i]
            val bufferedLen = i - cursor + 1
            val isSentenceEnd = ch == '!' || ch == '?' || ch == '؟' || ch == '؛' || ch == '\n' ||
                (ch == '.' && !(i > 0 && i + 1 < safeEndIndex && rawText[i - 1].isDigit() && rawText[i + 1].isDigit()))
            val isLongClauseEnd = (ch == ',' || ch == '،' || ch == ':') && bufferedLen >= 72

            if ((isSentenceEnd && bufferedLen >= 14) || isLongClauseEnd) {
                val slice = rawText.substring(cursor, i + 1).trim()
                if (slice.isNotBlank()) {
                    result.add(slice)
                }
                cursor = i + 1
            }
            i++
        }

        if (flushAll && cursor < safeEndIndex) {
            val tail = rawText.substring(cursor, safeEndIndex).trim()
            if (tail.isNotBlank()) {
                result.add(tail)
            }
            cursor = safeEndIndex
        }
        return result to cursor
    }

    private suspend fun speakSingleSentenceOfflineSuspend(
        cleanSentence: String,
        isArabic: Boolean,
        chunkIndex: Int
    ) {
        if (cleanSentence.isBlank()) return
        if (!isOfflineTtsInitialized || offlineTts == null) return
        withContext(Dispatchers.Main.immediate) {
            _activeVoiceName.value = "${currentProfile.displayName} (Instant HD)"
            _isSpeakingState.value = true
            setupBestOfflineFallbackVoice(isArabic = isArabic)
            offlineTts?.setPitch(OFFLINE_FALLBACK_PITCH)
            offlineTts?.setSpeechRate(OFFLINE_FALLBACK_SPEECH_RATE)
        }

        val uid = "rabbit_live_chunk_${chunkIndex}_${System.nanoTime()}"
        val waiter = CompletableDeferred<Unit>()
        offlineUtteranceWaiters[uid] = waiter
        try {
            val status = withContext(Dispatchers.Main.immediate) {
                offlineTts?.speak(cleanSentence.take(3200), TextToSpeech.QUEUE_ADD, null, uid)
                    ?: TextToSpeech.ERROR
            }
            if (status != TextToSpeech.SUCCESS) {
                offlineUtteranceWaiters.remove(uid)
                return
            }
            withTimeoutOrNull(18_000L) {
                waiter.await()
            }
        } finally {
            offlineUtteranceWaiters.remove(uid)
        }
    }

    /**
     * Speaks full text:
     * - Online: generates expressive Gemini neural audio sentence-by-sentence (`gemini-3.1-flash-tts-preview`)
     *   and starts playing sentence 1 immediately while pre-fetching subsequent sentences concurrently.
     * - Offline: automatically uses local Android TextToSpeech locked at pitch = 1.0f, rate = 1.05f.
     */
    fun speak(text: String, utteranceId: String = "rabbit_human_speech") {
        if (text.isBlank()) return
        stop()

        val isArabicText = text.any { it in '\u0600'..'\u06FF' }
        val cleanSpeechText = cleanMarkdownForHumanSpeech(text, isArabicText)
        if (cleanSpeechText.isBlank()) return

        currentIsArabic = isArabicText

        if (!isInternetAvailable()) {
            speakWithOfflineFallback(cleanSpeechText, utteranceId, isAlreadyCleaned = true)
            return
        }

        val profileSnapshot = currentProfile
        _activeVoiceName.value = "${profileSnapshot.displayName} (Rabbit Neural)"
        requestSpeechAudioFocus()
        _isSpeakingState.value = true

        val sentences = splitIntoSentencesForStreaming(cleanSpeechText)
        if (sentences.isEmpty()) {
            _isSpeakingState.value = false
            abandonAudioFocus()
            return
        }

        activeSpeechJob = ttsScope.launch {
            try {
                speakSentencesViaNeuralStream(
                    sentences = sentences,
                    fullCleanedText = cleanSpeechText,
                    profile = profileSnapshot,
                    utteranceId = utteranceId
                )
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Log.w(TAG, "Neural TTS pipeline interrupted, falling back offline: ${e.message}")
                speakWithOfflineFallback(cleanSpeechText, utteranceId, isAlreadyCleaned = true)
            }
        }
    }

    private suspend fun speakSentencesViaNeuralStream(
        sentences: List<String>,
        fullCleanedText: String,
        profile: AiVoiceProfile,
        utteranceId: String
    ) = coroutineScope {
        val model = getNeuralTtsModel(profile.neuralVoiceName)
        var playedAnyAudio = false

        var currentSynthesis: Deferred<Pair<ByteArray, String>?> = async(Dispatchers.IO) {
            synthesizeSingleSentenceAudio(model, sentences[0], timeoutMs = 12_000L)
        }

        for (index in sentences.indices) {
            if (!isActive) break
            val synthesized = currentSynthesis.await()

            // Start pre-fetching the next sentence immediately before starting playback of current sentence
            val nextSynthesis: Deferred<Pair<ByteArray, String>?>? = if (index + 1 < sentences.size && isActive) {
                async(Dispatchers.IO) {
                    synthesizeSingleSentenceAudio(model, sentences[index + 1], timeoutMs = 15_000L)
                }
            } else {
                null
            }

            if (synthesized != null && synthesized.first.isNotEmpty()) {
                playedAnyAudio = true
                playAudioBytesWithMediaPlayer(synthesized.first, synthesized.second)
            } else if (!playedAnyAudio && index == 0) {
                // First sentence failed neural synthesis (e.g., network interruption) -> fall back cleanly offline
                nextSynthesis?.cancel()
                speakWithOfflineFallback(fullCleanedText, utteranceId, isAlreadyCleaned = true)
                return@coroutineScope
            } else if (isActive) {
                nextSynthesis?.cancel()
                val remaining = sentences.drop(index).joinToString(" ")
                if (remaining.isNotBlank()) {
                    speakWithOfflineFallback(remaining, "${utteranceId}_rem_$index", isAlreadyCleaned = true)
                }
                return@coroutineScope
            }

            if (nextSynthesis != null) {
                currentSynthesis = nextSynthesis
            }
        }

        _isSpeakingState.value = false
        abandonAudioFocus()
        restorePreviewProfileIfNeeded()
        onSpeechCompleted?.invoke()
    }

    private suspend fun synthesizeSingleSentenceAudio(
        model: GenerativeModel,
        sentence: String,
        timeoutMs: Long = 14_000L
    ): Pair<ByteArray, String>? {
        return withTimeoutOrNull(timeoutMs) {
            try {
                val response = model.generateContent(sentence)
                val audioPart = response.inlineDataParts.firstOrNull { part ->
                    part.mimeType.startsWith("audio/", ignoreCase = true) && part.inlineData.isNotEmpty()
                } ?: response.inlineDataParts.firstOrNull { it.inlineData.isNotEmpty() }

                if (audioPart != null && audioPart.inlineData.isNotEmpty()) {
                    ensureWavPlayableBytes(audioPart.inlineData, audioPart.mimeType)
                } else {
                    null
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Log.w(TAG, "Gemini neural TTS synthesis failed for sentence: ${e.message}")
                null
            }
        }
    }

    private suspend fun playAudioBytesWithMediaPlayer(audioBytes: ByteArray, extension: String) {
        val tempFile = withContext(Dispatchers.IO) {
            val file = File.createTempFile("rabbit_neural_", ".$extension", appContext.cacheDir)
            FileOutputStream(file).use { it.write(audioBytes) }
            synchronized(tempAudioFiles) {
                tempAudioFiles.add(file)
            }
            file
        }

        try {
            suspendCancellableCoroutine<Unit> { cont ->
                var player: MediaPlayer? = null
                try {
                    player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(tempFile.absolutePath)
                        setOnPreparedListener { mp ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                try {
                                    mp.playbackParams = PlaybackParams()
                                        .setPitch(1.0f)
                                        .setSpeed(1.0f)
                                } catch (_: Exception) {}
                            }
                            mp.start()
                        }
                        setOnCompletionListener { mp ->
                            releaseMediaPlayerSafely(mp)
                            if (activeMediaPlayer === mp) activeMediaPlayer = null
                            if (cont.isActive) cont.resume(Unit)
                        }
                        setOnErrorListener { mp, what, extra ->
                            Log.w(TAG, "MediaPlayer neural audio error ($what, $extra)")
                            releaseMediaPlayerSafely(mp)
                            if (activeMediaPlayer === mp) activeMediaPlayer = null
                            if (cont.isActive) cont.resume(Unit)
                            true
                        }
                        activeMediaPlayer = this
                        prepareAsync()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed preparing MediaPlayer for neural audio: ${e.message}")
                    player?.let { releaseMediaPlayerSafely(it) }
                    activeMediaPlayer = null
                    if (cont.isActive) cont.resume(Unit)
                }

                cont.invokeOnCancellation {
                    player?.let { mp ->
                        releaseMediaPlayerSafely(mp)
                        if (activeMediaPlayer === mp) activeMediaPlayer = null
                    }
                }
            }
        } finally {
            try {
                tempFile.delete()
                synchronized(tempAudioFiles) {
                    tempAudioFiles.remove(tempFile)
                }
            } catch (_: Exception) {}
        }
    }

    private fun releaseMediaPlayerSafely(mp: MediaPlayer) {
        try {
            if (mp.isPlaying) {
                mp.stop()
            }
        } catch (_: Exception) {}
        try {
            mp.reset()
        } catch (_: Exception) {}
        try {
            mp.release()
        } catch (_: Exception) {}
    }

    internal fun speakWithOfflineFallback(
        text: String,
        utteranceId: String = "rabbit_offline_speech",
        isAlreadyCleaned: Boolean = false
    ) {
        val isArabicText = text.any { it in '\u0600'..'\u06FF' }
        val cleanSpeechText = if (isAlreadyCleaned) text else cleanMarkdownForHumanSpeech(text, isArabicText)
        if (cleanSpeechText.isBlank()) {
            _isSpeakingState.value = false
            abandonAudioFocus()
            return
        }

        _activeVoiceName.value = "${currentProfile.displayName} (Offline HD)"

        if (!isOfflineTtsInitialized || offlineTts == null) {
            pendingOfflineSpeechText = cleanSpeechText
            pendingOfflineSpeechUtteranceId = utteranceId
            return
        }
        pendingOfflineSpeechText = null
        setupBestOfflineFallbackVoice(isArabic = isArabicText)

        // Strictly enforce zero-distortion offline fallback parameters
        offlineTts?.setPitch(OFFLINE_FALLBACK_PITCH)
        offlineTts?.setSpeechRate(OFFLINE_FALLBACK_SPEECH_RATE)

        activeSpeechTextForRetry = cleanSpeechText
        offlineRetryAttempted = false
        requestSpeechAudioFocus()
        _isSpeakingState.value = true

        val maxLen = try {
            TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3500)
        } catch (_: Exception) {
            3500
        }

        if (cleanSpeechText.length <= maxLen) {
            offlineTts?.speak(cleanSpeechText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } else {
            val chunks = splitIntoSpeechChunks(cleanSpeechText, maxLen)
            for (i in chunks.indices) {
                val queueMode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val chunkId = if (i == chunks.lastIndex) utteranceId else "${utteranceId}_chunk_$i"
                offlineTts?.speak(chunks[i], queueMode, null, chunkId)
            }
        }
    }

    fun previewVoice(profile: AiVoiceProfile, sampleText: String) {
        val originalProfile = pendingRestoreProfile ?: currentProfile
        pendingRestoreProfile = originalProfile
        currentProfile = profile
        _activeVoiceName.value = "${profile.displayName} (Rabbit Neural)"
        val isArabicText = sampleText.any { it in '\u0600'..'\u06FF' }
        if (isOfflineTtsInitialized) {
            setupBestOfflineFallbackVoice(isArabic = isArabicText)
        }
        speak(sampleText, "rabbit_preview_${profile.id}")
    }

    /**
     * Converts Gemini audio bytes (`audio/wav`, `audio/mp3`, or raw `audio/L16;codec=pcm;rate=24000`)
     * into a ready-to-play container + file extension for MediaPlayer.
     */
    internal fun ensureWavPlayableBytes(audioBytes: ByteArray, mimeType: String): Pair<ByteArray, String> {
        if (audioBytes.size >= 4) {
            // Check RIFF/WAV header
            if (audioBytes[0] == 'R'.code.toByte() && audioBytes[1] == 'I'.code.toByte() &&
                audioBytes[2] == 'F'.code.toByte() && audioBytes[3] == 'F'.code.toByte()
            ) {
                return audioBytes to "wav"
            }
            // Check ID3 or MP3 frame sync
            if ((audioBytes[0] == 'I'.code.toByte() && audioBytes[1] == 'D'.code.toByte() && audioBytes[2] == '3'.code.toByte()) ||
                (audioBytes[0] == 0xFF.toByte() && (audioBytes[1].toInt() and 0xE0) == 0xE0)
            ) {
                return audioBytes to "mp3"
            }
            // Check Ogg/Opus
            if (audioBytes[0] == 'O'.code.toByte() && audioBytes[1] == 'g'.code.toByte() &&
                audioBytes[2] == 'g'.code.toByte() && audioBytes[3] == 'S'.code.toByte()
            ) {
                return audioBytes to "ogg"
            }
        }

        val lowerMime = mimeType.lowercase()
        return when {
            lowerMime.contains("mp3") || lowerMime.contains("mpeg") -> audioBytes to "mp3"
            lowerMime.contains("ogg") || lowerMime.contains("opus") -> audioBytes to "ogg"
            lowerMime.contains("aac") || lowerMime.contains("m4a") -> audioBytes to "m4a"
            lowerMime.contains("wav") -> audioBytes to "wav"
            else -> {
                // Raw 16-bit PCM (e.g. audio/L16;codec=pcm;rate=24000 or audio/pcm)
                val sampleRate = Regex("""rate=(\d+)""").find(lowerMime)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
                wrapPcmAsWav(audioBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16) to "wav"
            }
        }
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int = 24000,
        channels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeIntLE(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
            out.write((value shr 16) and 0xFF)
            out.write((value shr 24) and 0xFF)
        }

        fun writeShortLE(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
        }

        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeIntLE(chunkSize)
        out.write("WAVE".toByteArray(Charsets.US_ASCII))
        out.write("fmt ".toByteArray(Charsets.US_ASCII))
        writeIntLE(16) // PCM subchunk size
        writeShortLE(1) // AudioFormat = PCM (1)
        writeShortLE(channels)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(blockAlign)
        writeShortLE(bitsPerSample)
        out.write("data".toByteArray(Charsets.US_ASCII))
        writeIntLE(dataSize)
        out.write(pcmData)
        return out.toByteArray()
    }

    /**
     * Splits text into natural sentences for zero-delay sentence-by-sentence neural streaming.
     * Merges tiny fragments and keeps chunks under ~240 chars so sentence 1 arrives immediately.
     */
    internal fun splitIntoSentencesForStreaming(text: String, maxSentenceLen: Int = 240): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()

        val rawSentences = clean.split(Regex("(?<=[.!?؛؟])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<String>()
        for (sentence in rawSentences) {
            if (sentence.length <= maxSentenceLen) {
                if (result.isNotEmpty() && result.last().length < 22 && (result.last().length + sentence.length + 1) <= maxSentenceLen) {
                    val prev = result.removeAt(result.lastIndex)
                    result.add("$prev $sentence")
                } else {
                    result.add(sentence)
                }
            } else {
                // Break overly long sentences cleanly on commas/spaces
                val subParts = splitIntoSpeechChunks(sentence, maxSentenceLen)
                result.addAll(subParts)
            }
        }
        return if (result.isEmpty()) listOf(clean) else result
    }

    private fun splitIntoSpeechChunks(fullText: String, maxChunkSize: Int): List<String> {
        val result = mutableListOf<String>()
        val paragraphs = fullText.split("\n\n", "\n")
        var currentChunk = StringBuilder()

        for (para in paragraphs) {
            val trimmed = para.trim()
            if (trimmed.isEmpty()) continue

            if (currentChunk.length + trimmed.length + 2 > maxChunkSize) {
                if (currentChunk.isNotEmpty()) {
                    result.add(currentChunk.toString())
                    currentChunk = StringBuilder()
                }
                if (trimmed.length > maxChunkSize) {
                    val sentences = trimmed.split(Regex("(?<=[.,!?؛؟،])\\s+"))
                    for (sentence in sentences) {
                        if (currentChunk.length + sentence.length + 2 > maxChunkSize) {
                            if (currentChunk.isNotEmpty()) {
                                result.add(currentChunk.toString())
                                currentChunk = StringBuilder()
                            }
                        }
                        if (currentChunk.isNotEmpty()) currentChunk.append(" ")
                        currentChunk.append(sentence)
                    }
                } else {
                    currentChunk.append(trimmed)
                }
            } else {
                if (currentChunk.isNotEmpty()) currentChunk.append(". ")
                currentChunk.append(trimmed)
            }
        }

        if (currentChunk.isNotEmpty()) {
            result.add(currentChunk.toString())
        }
        return if (result.isEmpty()) listOf(fullText) else result
    }

    private fun stripEmojiAndPictographs(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmojiOrPictograph = (cp in 0x1F000..0x1FAFF) ||
                (cp in 0x2600..0x27BF) ||
                cp == 0xFE0F || cp == 0x200D
            if (!isEmojiOrPictograph) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString()
    }

    internal fun cleanMarkdownForHumanSpeech(raw: String, isArabic: Boolean): String {
        var text = stripEmojiAndPictographs(raw)
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
            .replace(Regex("[#*`_~|>]"), "")
            .replace("---", ", ")
            .replace(Regex("(?m)^(\\d+)\\.\\s*"), "$1, ")
            .replace(Regex("(?m)^[-•▪▸→↗]\\s+"), ", ")
            .replace(Regex("[✓✕✔]"), "")

        text = if (isArabic) {
            text.replace("km/h", " كيلومتر في الساعة ")
                .replace("EGP", " جنيه مصري ")
        } else {
            text.replace("km/h", " kilometers per hour ")
                .replace("EGP", " Egyptian pounds ")
        }

        return text
            .replace(Regex("\\n+"), ". ")
            .replace(Regex("\\.\\s*\\."), ".")
            .replace(Regex(",\\s*,"), ",")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+([.,!?؛؟])"), "$1")
            .trim()
    }

    var isBackgroundStreamingEnabled: Boolean = true

    fun bindLifecycle(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onPause(owner: LifecycleOwner) {
                if (!isBackgroundStreamingEnabled) {
                    stop()
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                if (!isBackgroundStreamingEnabled) {
                    stop()
                }
            }

            override fun onDestroy(owner: LifecycleOwner) {
                shutdown()
            }
        })
    }

    fun stop() {
        liveSpeechChannel?.close()
        liveSpeechChannel = null
        liveDispatchedOffset = 0
        offlineUtteranceWaiters.values.forEach { it.complete(Unit) }
        offlineUtteranceWaiters.clear()

        activeSpeechJob?.cancel()
        activeSpeechJob = null
        pendingOfflineSpeechText = null
        activeSpeechTextForRetry = null

        activeMediaPlayer?.let { mp ->
            releaseMediaPlayerSafely(mp)
        }
        activeMediaPlayer = null

        synchronized(tempAudioFiles) {
            tempAudioFiles.forEach { file ->
                try {
                    file.delete()
                } catch (_: Exception) {}
            }
            tempAudioFiles.clear()
        }

        if (offlineTts != null) {
            try {
                offlineTts?.stop()
            } catch (_: Exception) {}
        }
        _isSpeakingState.value = false
        abandonAudioFocus()
    }

    fun shutdown() {
        stop()
        try {
            offlineTts?.shutdown()
        } catch (_: Exception) {}
        offlineTts = null
        isOfflineTtsInitialized = false
        try {
            ttsScope.cancel()
        } catch (_: Exception) {}
    }
}
