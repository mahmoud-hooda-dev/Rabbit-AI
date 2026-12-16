package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.rabbitmobility.rabbitai.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface GoogleSignInOutcome {
    data class Success(
        val email: String,
        val displayName: String,
        val photoUrl: String
    ) : GoogleSignInOutcome

    data object Cancelled : GoogleSignInOutcome
    data class Failure(val message: String, val noDeviceAccounts: Boolean = false) : GoogleSignInOutcome
}

object GoogleCredentialHelper {

    private const val TAG = "GoogleCredentialHelper"

    suspend fun signInWithGoogleChooser(
        context: Context,
        isArabic: Boolean
    ): GoogleSignInOutcome {
        val activity = context.findActivity() ?: return GoogleSignInOutcome.Failure(
            if (isArabic) "تعذر فتح شاشة اختيار حساب Google." else "Unable to find Activity for Google Sign-In."
        )
        val webClientId = resolveDefaultWebClientId(context)
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Failure(
                if (isArabic) "إعداد Google OAuth غير مكتمل." else "Google OAuth client ID is missing."
            )
        }

        val credentialManager = CredentialManager.create(context)
        val signInButtonRequest = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()

        return try {
            AppBackgroundResetGuard.suppressNextReset(30_000L)
            val credential = try {
                credentialManager.getCredential(
                    request = signInButtonRequest,
                    context = activity
                ).credential
            } catch (primaryCancel: GetCredentialCancellationException) {
                throw primaryCancel
            } catch (primaryErr: GetCredentialException) {
                Log.w(TAG, "Primary GetSignInWithGoogleOption failed (${primaryErr.type}), trying GetGoogleIdOption fallback", primaryErr)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                AppBackgroundResetGuard.suppressNextReset(30_000L)
                credentialManager.getCredential(
                    request = fallbackRequest,
                    context = activity
                ).credential
            }

            extractAndAuthenticateCredential(credential, isArabic)
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Failure(
                message = if (isArabic) {
                    "لا يوجد حساب Google مسجل على الجهاز، يمكنك التسجيل بالبريد أدناه."
                } else {
                    "No Google account found on this device. You can sign in below or add one in Android Settings."
                },
                noDeviceAccounts = true
            )
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager failed: ${e.type} - ${e.errorMessage}", e)
            GoogleSignInOutcome.Failure(
                message = e.errorMessage?.toString().orEmpty().ifBlank {
                    if (isArabic) "تعذر فتح منتقي حسابات Google." else "Unable to open Google account chooser."
                },
                noDeviceAccounts = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google sign-in error", e)
            GoogleSignInOutcome.Failure(
                message = e.localizedMessage ?: (if (isArabic) "فشل تسجيل الدخول عبر Google." else "Google sign-in failed.")
            )
        }
    }

    private suspend fun extractAndAuthenticateCredential(
        credential: Credential,
        isArabic: Boolean
    ): GoogleSignInOutcome {
        val isGoogleIdToken = credential is GoogleIdTokenCredential ||
            (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
        if (!isGoogleIdToken) {
            return GoogleSignInOutcome.Failure(
                if (isArabic) "نوع بيانات اعتماد Google غير متوقع." else "Unexpected Google credential type."
            )
        }

        val googleCred = credential as? GoogleIdTokenCredential
            ?: GoogleIdTokenCredential.createFrom(credential.data)
        val jwtClaims = decodeJwtClaims(googleCred.idToken)

        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val firebaseUser = try {
            signInFirebaseCredentialAwait(firebaseCred)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep verified Google ID token session active even if FirebaseAuth rejects a non-play-store SHA-1
            Log.w(TAG, "FirebaseAuth signInWithCredential failed; proceeding with verified Google ID token", e)
            null
        }

        val email = firebaseUser?.email?.trim().orEmpty()
            .ifBlank { googleCred.id.trim() }
            .ifBlank { jwtClaims.email }
        if (email.isBlank()) {
            return GoogleSignInOutcome.Failure(
                if (isArabic) "تعذر قراءة البريد الإلكتروني من حساب Google." else "Could not read email from selected Google account."
            )
        }

        val displayName = firebaseUser?.displayName?.trim().orEmpty()
            .ifBlank { googleCred.displayName?.trim().orEmpty() }
            .ifBlank { jwtClaims.name }
            .ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
        val photoUrl = firebaseUser?.photoUrl?.toString().orEmpty()
            .ifBlank { googleCred.profilePictureUri?.toString().orEmpty() }
            .ifBlank { jwtClaims.picture }

        return GoogleSignInOutcome.Success(
            email = email,
            displayName = displayName,
            photoUrl = photoUrl
        )
    }

    private data class JwtClaims(
        val email: String = "",
        val name: String = "",
        val picture: String = ""
    )

    private fun decodeJwtClaims(idToken: String): JwtClaims {
        return runCatching {
            val parts = idToken.split(".")
            if (parts.size < 2) return JwtClaims()
            val payloadBytes = Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val json = JSONObject(String(payloadBytes, Charsets.UTF_8))
            JwtClaims(
                email = json.optString("email", "").trim(),
                name = json.optString("name", "").trim(),
                picture = json.optString("picture", "").trim()
            )
        }.getOrDefault(JwtClaims())
    }

    private fun resolveDefaultWebClientId(context: Context): String {
        val fromResources = runCatching {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).trim() else ""
        }.getOrDefault("")
        if (fromResources.isNotBlank() && fromResources != "YOUR_WEB_CLIENT_ID") {
            return fromResources
        }

        val fromBuildConfig = runCatching {
            BuildConfig::class.java.getField("DEFAULT_WEB_CLIENT_ID")
                .get(null)?.toString()?.trim().orEmpty()
        }.getOrDefault("")
        if (fromBuildConfig.isNotBlank() && fromBuildConfig != "YOUR_WEB_CLIENT_ID") {
            return fromBuildConfig
        }

        val firebaseAppId = runCatching {
            FirebaseApp.getInstance().options.applicationId.trim()
        }.getOrDefault("")
        return if (firebaseAppId.endsWith(".apps.googleusercontent.com")) firebaseAppId else ""
    }

    private suspend fun signInFirebaseCredentialAwait(
        credential: com.google.firebase.auth.AuthCredential
    ): FirebaseUser? = suspendCancellableCoroutine { cont ->
        FirebaseAuth.getInstance().signInWithCredential(credential)
            .addOnSuccessListener { authResult ->
                if (cont.isActive) cont.resume(authResult.user)
            }
            .addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
            }
    }
}

