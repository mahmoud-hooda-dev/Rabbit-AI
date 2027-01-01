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
 * Clears any stale or rejected Firebase App Check debug secret so future launches
 * never attach an invalid X-Firebase-AppCheck header.
 */
fun clearInvalidAppCheckState(context: Context? = cachedAppContext) {
    val ctx = context?.applicationContext ?: return
    runCatching {
        val app = FirebaseApp.getApps(ctx).firstOrNull() ?: return
        val persistenceKey = app.persistenceKey
        val appId = app.options.applicationId
        ctx.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
            .edit()
            .remove(DEBUG_SECRET_KEY)
            .apply()
        ctx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(META_HAS_EXPLICIT_TOKEN, false)
            .putString(META_REJECTED_APP_ID, appId)
            .apply()
        FirebaseAppCheck.getInstance().setTokenAutoRefreshEnabled(false)
        Log.w(TAG, "Cleared stale/rejected App Check debug token for appId=$appId.")
    }
}

/**
 * Safely configures Firebase App Check without ever attaching invalid/unregistered tokens
 * on emulators, debug launches lacking a harness token, or devices without Play Integrity.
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

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            if (!intentToken.isNullOrEmpty()) {
                // Synchronous commit() ensures the debug token is written before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentToken)
                    .commit()
                metaPrefs.edit()
                    .putString(META_TOKEN_APP_ID, appId)
                    .putBoolean(META_HAS_EXPLICIT_TOKEN, true)
                    .remove(META_REJECTED_APP_ID)
                    .commit()
                if (!installedFactoryOnce) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    installedFactoryOnce = true
                }
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
            } else {
                val storedTokenAppId = metaPrefs.getString(META_TOKEN_APP_ID, "").orEmpty()
                val hadExplicitToken = metaPrefs.getBoolean(META_HAS_EXPLICIT_TOKEN, false)
                val wasRejected = metaPrefs.getString(META_REJECTED_APP_ID, "").orEmpty() == appId
                val cachedSecret = debugPrefs.getString(DEBUG_SECRET_KEY, "").orEmpty()

                if (hadExplicitToken && !wasRejected && storedTokenAppId == appId && cachedSecret.isNotBlank()) {
                    if (!installedFactoryOnce) {
                        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                            DebugAppCheckProviderFactory.getInstance()
                        )
                        installedFactoryOnce = true
                    }
                    Log.d(TAG, "Reusing previously registered App Check debug token.")
                } else {
                    // Never install DebugAppCheckProviderFactory with an unregistered random secret —
                    // doing so attaches an invalid X-Firebase-AppCheck header and causes HTTP 403.
                    debugPrefs.edit().remove(DEBUG_SECRET_KEY).apply()
                    metaPrefs.edit().putBoolean(META_HAS_EXPLICIT_TOKEN, false).apply()
                    FirebaseAppCheck.getInstance().setTokenAutoRefreshEnabled(false)
                    Log.w(TAG, "No valid App Check debug token for appId=$appId; skipping DebugAppCheckProviderFactory to avoid invalid token errors.")
                }
            }
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            val siteKey = if (resId != 0) context.getString(resId).trim() else ""
            val isUsableKey = siteKey.isNotBlank() && siteKey != PLACEHOLDER_RECAPTCHA_KEY
            if (isUsableKey && !isLikelyEmulator()) {
                if (!installedFactoryOnce) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    installedFactoryOnce = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                }
            } else {
                FirebaseAppCheck.getInstance().setTokenAutoRefreshEnabled(false)
                Log.w(TAG, "Skipping RecaptchaAppCheckProviderFactory (emulator=${isLikelyEmulator()}, usableKey=$isUsableKey).")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
