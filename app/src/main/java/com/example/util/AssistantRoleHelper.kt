package com.example.util

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Manages checking & requesting Android Default Digital AI Assistant role (`RoleManager.ROLE_ASSISTANT`)
 * as well as opening Press-and-Hold Side Button / Digital Assistant system settings.
 */
object AssistantRoleHelper {

    private const val PREFS_NAME = "rabbit_assistant_prefs"
    private const val KEY_ONBOARD_PROMPT_HANDLED = "default_assistant_prompt_handled"

    fun isAssistantRoleSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun isDefaultAssistantHeld(context: Context): Boolean {
        return try {
            val secureMatch = runCatching {
                val assistant = Settings.Secure.getString(context.contentResolver, "assistant").orEmpty()
                val voiceService = Settings.Secure.getString(context.contentResolver, "voice_interaction_service").orEmpty()
                assistant.contains(context.packageName, ignoreCase = true) ||
                    voiceService.contains(context.packageName, ignoreCase = true)
            }.getOrDefault(false)

            if (secureMatch) return true

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleAvailable(RoleManager.ROLE_ASSISTANT) == true &&
                    roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun createRequestAssistantRoleIntent(context: Context): Intent? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
                } else {
                    null
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun createVoiceInputSettingsIntent(newTask: Boolean = true): Intent {
        return Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
            if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createManageDefaultAppsSettingsIntent(newTask: Boolean = true): Intent {
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createDeviceSettingsFallbackIntent(newTask: Boolean = true): Intent {
        return Intent(Settings.ACTION_SETTINGS).apply {
            if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Ordered list of Android Settings intents that take the user directly to the page where
     * they can change their Default Digital Assistant setting.
     */
    fun createDefaultAssistantSettingsIntents(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        newTask: Boolean = true
    ): List<Intent> {
        val mfr = manufacturer.lowercase()
        val preferDefaultAppsFirst = mfr.contains("samsung") ||
            mfr.contains("xiaomi") ||
            mfr.contains("redmi") ||
            mfr.contains("poco") ||
            mfr.contains("oppo") ||
            mfr.contains("realme") ||
            mfr.contains("oneplus") ||
            mfr.contains("vivo")

        return if (preferDefaultAppsFirst) {
            listOf(
                createManageDefaultAppsSettingsIntent(newTask = newTask),
                createVoiceInputSettingsIntent(newTask = newTask),
                createDeviceSettingsFallbackIntent(newTask = newTask)
            )
        } else {
            listOf(
                createVoiceInputSettingsIntent(newTask = newTask),
                createManageDefaultAppsSettingsIntent(newTask = newTask),
                createDeviceSettingsFallbackIntent(newTask = newTask)
            )
        }
    }

    fun openDefaultAssistantSettingsPage(
        context: Context,
        launchWithResult: ((Intent) -> Unit)? = null
    ): Boolean {
        // Always launch Android Settings in its own task (FLAG_ACTIVITY_NEW_TASK) so Settings
        // never stays attached inside MainActivity's task stack when the user long-presses later.
        val candidates = createDefaultAssistantSettingsIntents(newTask = true)
        val pm = context.packageManager

        val ordered = candidates.sortedByDescending { intent ->
            try {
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

        for (intent in ordered) {
            try {
                if (launchWithResult != null) {
                    launchWithResult(intent)
                } else {
                    ContextCompat.startActivity(context, intent, null)
                }
                return true
            } catch (_: Exception) {
                // Try next fallback settings screen
            }
        }
        return false
    }

    fun shouldShowDownloadAssistantPrompt(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (isDefaultAssistantHeld(context)) return false
        return !prefs.getBoolean(KEY_ONBOARD_PROMPT_HANDLED, false)
    }

    fun markAssistantPromptHandled(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARD_PROMPT_HANDLED, true)
            .apply()
    }

    fun getSideButtonGuideText(isArabic: Boolean, manufacturer: String = Build.MANUFACTURER.orEmpty()): String {
        val mfr = manufacturer.lowercase()
        return if (isArabic) {
            when {
                mfr.contains("samsung") ->
                    "على أجهزة Samsung: افتح الإعدادات ← الميزات المتقدمة ← الزر الجانبي (Side button) ← اضغط مطولاً ← اختر المساعد الرقمي Rabbit AI."
                mfr.contains("google") ->
                    "على أجهزة Pixel: افتح الإعدادات ← النظام ← الإيماءات ← الضغط مطولاً على زر التشغيل ← اختر المساعد الرقمي Rabbit AI."
                else ->
                    "لتفعيل الضغط المطول على زر التشغيل: اجعل Rabbit AI المساعد الرقمي الافتراضي ثم فعّل المساعد في إعدادات زر الطاقة/الجانبي."
            }
        } else {
            when {
                mfr.contains("samsung") ->
                    "On Samsung: Settings → Advanced features → Side button → Long press → Digital assistant app → choose Rabbit AI."
                mfr.contains("google") ->
                    "On Pixel: Settings → System → Gestures → Press & hold power button → Digital assistant, with Rabbit AI as default."
                else ->
                    "Set Rabbit AI as your Default Digital Assistant, then enable Press & Hold Side/Power button to launch assistant in System Settings."
            }
        }
    }
}
