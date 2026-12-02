package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.assistant.AssistantWakeActivity
import com.example.util.AssistantRoleHelper
import com.example.util.LiquidHaptics
import com.example.util.RabbitDeviceActionExecutor
import com.example.util.UpdateNotificationHelper
import com.example.util.VoiceRecognizerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ApiCompatibilityRobolectricTest {

    @Test
    @Config(sdk = [26])
    fun android8Api26CompatibilityWorks() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        assertEquals(Build.VERSION_CODES.O, Build.VERSION.SDK_INT)

        // Core library desugaring (java.time) on Android 8.0
        val now = Instant.now()
        val today = LocalDate.now()
        val elapsed = Duration.ofMillis(1250)
        assertNotNull(now)
        assertNotNull(today)
        assertEquals(1250L, elapsed.toMillis())

        // AssistantRoleHelper gracefully skips RoleManager (API 29+) and uses Settings fallback on API 26
        assertFalse(AssistantRoleHelper.isAssistantRoleSupported())
        var launchedAction: String? = null
        assertTrue(AssistantRoleHelper.openDefaultAssistantSettingsPage(context) { launchedAction = it.action })
        assertNotNull(launchedAction)

        // Haptics & Notifications on API 26
        val haptics = LiquidHaptics(context)
        haptics.click()
        haptics.messageDelivered()
        UpdateNotificationHelper.showUpdateNotification(context, "3.0", "Update", "Notes")

        // VoiceRecognizerManager & RabbitDeviceActionExecutor on API 26
        val voice = VoiceRecognizerManager(context)
        assertFalse(voice.hasRecordAudioPermission())
        assertNotNull(voice.buildFallbackRecognizerIntent(isArabic = false))
        voice.destroy()

        registerMockWhatsApp(context)
        val res = RabbitDeviceActionExecutor.tryExecuteQuickCommand(context, "Open WhatsApp")
        assertNotNull(res)
        assertTrue(res!!.handled)
        assertTrue(res.succeeded)

        // AssistantWakeActivity creates cleanly with legacy FLAG_SHOW_WHEN_LOCKED/FLAG_TURN_SCREEN_ON on API 26
        val wakeController = Robolectric.buildActivity(
            AssistantWakeActivity::class.java,
            Intent(context, AssistantWakeActivity::class.java)
        ).create()
        assertNotNull(wakeController.get())
    }

    @Test
    @Config(sdk = [36])
    fun android16LatestSdkCompatibilityWorks() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        assertEquals(36, Build.VERSION.SDK_INT)

        // Core library desugaring (java.time) on API 36
        assertEquals(3L, Duration.ofSeconds(3).seconds)

        // AssistantRoleHelper supports RoleManager on API 36
        assertTrue(AssistantRoleHelper.isAssistantRoleSupported())

        // Haptics & Notifications on API 36
        val haptics = LiquidHaptics(context)
        haptics.click()
        haptics.successRipple()
        UpdateNotificationHelper.showUpdateNotification(context, "3.0", "Update", "Notes")

        // VoiceRecognizerManager & RabbitDeviceActionExecutor on API 36 (TIRAMISU+ ResolveInfoFlags)
        val voice = VoiceRecognizerManager(context)
        assertFalse(voice.hasRecordAudioPermission())
        voice.isOnDeviceRecognitionAvailable()
        voice.destroy()

        registerMockWhatsApp(context)
        val multi = RabbitDeviceActionExecutor.tryExecuteQuickCommand(
            context,
            "Open camera take a pic and then open whatsapp and search Ahmed"
        )
        assertNotNull(multi)
        assertTrue(multi!!.handled)
        assertEquals(2, multi.steps.size)

        // AssistantWakeActivity creates cleanly with setShowWhenLocked/setTurnScreenOn + WindowCompat on API 36
        val wakeController = Robolectric.buildActivity(
            AssistantWakeActivity::class.java,
            Intent(context, AssistantWakeActivity::class.java)
        ).create()
        assertNotNull(wakeController.get())
    }

    private fun registerMockWhatsApp(context: Application) {
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val waComponent = ComponentName("com.whatsapp", "com.whatsapp.Main")
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(
            waComponent,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
        )
    }
}
