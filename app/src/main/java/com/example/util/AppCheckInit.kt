package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.rabbitmobility.rabbitai.BuildConfig

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PLACEHOLDER_RECAPTCHA_KEY = "recaptcha-site-key-pending-publish"

private const val META_PREFS_NAME = "rabbit_appcheck_meta"
private const val META_TOKEN_APP_ID = "token_app_id"
private const val META_HAS_EXPLICIT_TOKEN = "has_explicit_intent_token"
private const val META_REJECTED_APP_ID = "rejected_app_id"

@Volatile
private var cachedAppContext: Context? = null

@Volatile
private var installedFactoryOnce: Boolean = false

fun isLikelyEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
    val model = Build.MODEL.orEmpty().lowercase()
    val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
    val brand = Build.BRAND.orEmpty().lowercase()
    val device = Build.DEVICE.orEmpty().lowercase()
    val product = Build.PRODUCT.orEmpty().lowercase()
    val hardware = Build.HARDWARE.orEmpty().lowercase()
    return fingerprint.startsWith("generic") ||
        fingerprint.contains("vbox") ||
        fingerprint.contains("test-keys") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        manufacturer.contains("genymotion") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        product.contains("sdk_gphone") ||
        product.contains("sdk") ||
        (brand.startsWith("generic") && device.startsWith("generic"))
}

/**
 * Logs App Check rejection diagnostics without permanently poisoning subsequent launches
 * or disabling token auto-refresh for the rest of the session.
 */
fun clearInvalidAppCheckState(context: Context? = cachedAppContext) {
    val ctx = context?.applicationContext ?: return
    runCatching {
        val app = FirebaseApp.getApps(ctx).firstOrNull() ?: return
        val appId = app.options.applicationId
        ctx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(META_REJECTED_APP_ID)
            .apply()
        Log.w(TAG, "App Check token refresh reported an issue for appId=$appId; allowing automatic retry on next request.")
    }
}

/**
 * Configures Firebase App Check for both debug (AI Studio preview) and signed release APKs:
 * - Debug: synchronously commits any launch Intent debug token and installs DebugAppCheckProviderFactory.
 * - Release: installs RecaptchaAppCheckProviderFactory whenever a real recaptcha_site_key is configured.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    cachedAppContext = context.applicationContext
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val app = FirebaseApp.getInstance()
        val appId = app.options.applicationId
        val persistenceKey = app.persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

        // Clear any legacy sticky rejection flag from earlier builds
        if (metaPrefs.contains(META_REJECTED_APP_ID)) {
            metaPrefs.edit().remove(META_REJECTED_APP_ID).commit()
        }

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            if (!intentToken.isNullOrEmpty()) {
                // CRITICAL: Synchronous commit() ensures the secret is written before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentToken)
                    .commit()
                metaPrefs.edit()
                    .putString(META_TOKEN_APP_ID, appId)
                    .putBoolean(META_HAS_EXPLICIT_TOKEN, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
            } else {
                Log.d(TAG, "No debug token in launch Intent; reusing stored secret if present.")
            }

            if (!installedFactoryOnce) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                FirebaseAppCheck.getInstance().setTokenAutoRefreshEnabled(true)
                installedFactoryOnce = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            val siteKey = if (resId != 0) context.getString(resId).trim() else ""
            val isUsableKey = siteKey.isNotBlank() && siteKey != PLACEHOLDER_RECAPTCHA_KEY
            if (isUsableKey) {
                if (!installedFactoryOnce) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    FirebaseAppCheck.getInstance().setTokenAutoRefreshEnabled(true)
                    installedFactoryOnce = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                }
            } else {
                Log.w(TAG, "Skipping RecaptchaAppCheckProviderFactory: recaptcha_site_key is missing or placeholder.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
