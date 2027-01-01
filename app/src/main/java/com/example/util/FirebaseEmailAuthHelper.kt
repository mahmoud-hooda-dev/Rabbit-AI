package com.example.util

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest

sealed interface EmailAuthStartOutcome {
    data class VerificationEmailSent(val email: String, val firebaseUid: String) : EmailAuthStartOutcome
    data class AlreadyVerified(val email: String, val firebaseUid: String, val displayName: String) : EmailAuthStartOutcome
    data class Error(val messageEn: String, val messageAr: String) : EmailAuthStartOutcome
}

sealed interface EmailVerifyCheckOutcome {
    data class Verified(val email: String, val firebaseUid: String, val displayName: String) : EmailVerifyCheckOutcome
    data class NotVerifiedYet(val messageEn: String, val messageAr: String) : EmailVerifyCheckOutcome
    data class Error(val messageEn: String, val messageAr: String) : EmailVerifyCheckOutcome
}

sealed interface EmailResendOutcome {
    data object Sent : EmailResendOutcome
    data class Error(val messageEn: String, val messageAr: String) : EmailResendOutcome
}

/**
 * Real Firebase Email & Password authentication with mandatory inbox email verification.
 */
object FirebaseEmailAuthHelper {

    private const val TAG = "FirebaseEmailAuth"
    const val RESEND_COOLDOWN_SECONDS = 60

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val clean = normalizeEmail(raw)
        return clean.length in 5..254 && !clean.contains("..") && EMAIL_REGEX.matches(clean)
    }

    fun looksLikeEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.contains('@') && trimmed.substringAfter('@').contains('.')
    }

    fun createAccountAndSendVerification(
        email: String,
        password: String,
        displayName: String,
        onOutcome: (EmailAuthStartOutcome) -> Unit
    ) {
        val cleanEmail = normalizeEmail(email)
        if (!isValidEmail(cleanEmail)) {
            onOutcome(
                EmailAuthStartOutcome.Error(
                    messageEn = "Please enter a valid email address.",
                    messageAr = "يرجى إدخال بريد إلكتروني صحيح."
                )
            )
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            auth.createUserWithEmailAndPassword(cleanEmail, password)
                .addOnCompleteListener { createTask ->
                    if (!createTask.isSuccessful) {
                        val ex = createTask.exception
                        Log.w(TAG, "createUserWithEmailAndPassword failed: ${ex?.message}")
                        val (en, ar) = mapFirebaseEmailError(ex)
                        onOutcome(EmailAuthStartOutcome.Error(en, ar))
                        return@addOnCompleteListener
                    }

                    val user = createTask.result?.user
                    if (user == null) {
                        onOutcome(
                            EmailAuthStartOutcome.Error(
                                messageEn = "Could not create your account. Please try again.",
                                messageAr = "تعذر إنشاء الحساب. يرجى المحاولة مجدداً."
                            )
                        )
                        return@addOnCompleteListener
                    }

                    val cleanName = displayName.trim()
                    if (cleanName.isNotBlank()) {
                        val profileUpdate = UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        user.updateProfile(profileUpdate)
                    }

                    sendVerificationEmailInternal(user, cleanEmail, onOutcome)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to initiate Firebase Email sign-up", e)
            val (en, ar) = mapFirebaseEmailError(e)
            onOutcome(EmailAuthStartOutcome.Error(en, ar))
        }
    }

    private fun sendVerificationEmailInternal(
        user: FirebaseUser,
        cleanEmail: String,
        onOutcome: (EmailAuthStartOutcome) -> Unit
    ) {
        user.sendEmailVerification()
            .addOnCompleteListener { verifyTask ->
                if (verifyTask.isSuccessful) {
                    Log.d(TAG, "Verification email sent to $cleanEmail")
                    onOutcome(
                        EmailAuthStartOutcome.VerificationEmailSent(
                            email = cleanEmail,
                            firebaseUid = user.uid
                        )
                    )
                } else {
                    val ex = verifyTask.exception
                    Log.w(TAG, "sendEmailVerification failed: ${ex?.message}")
                    val (en, ar) = mapFirebaseEmailError(ex)
                    // Account exists now; still surface verification screen so user can retry Resend
                    onOutcome(
                        EmailAuthStartOutcome.Error(
                            messageEn = "Account created, but we couldn't send the verification email yet: $en",
                            messageAr = "تم إنشاء الحساب، لكن تعذر إرسال رسالة التفعيل الآن: $ar"
                        )
                    )
                }
            }
    }

    fun signInWithEmail(
        email: String,
        password: String,
        onOutcome: (EmailAuthStartOutcome) -> Unit
    ) {
        val cleanEmail = normalizeEmail(email)
        if (!isValidEmail(cleanEmail)) {
            onOutcome(
                EmailAuthStartOutcome.Error(
                    messageEn = "Please enter a valid email address.",
                    messageAr = "يرجى إدخال بريد إلكتروني صحيح."
                )
            )
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            auth.signInWithEmailAndPassword(cleanEmail, password)
                .addOnCompleteListener { signInTask ->
                    if (!signInTask.isSuccessful) {
                        val ex = signInTask.exception
                        Log.w(TAG, "signInWithEmailAndPassword failed: ${ex?.message}")
                        val (en, ar) = mapFirebaseEmailError(ex)
                        onOutcome(EmailAuthStartOutcome.Error(en, ar))
                        return@addOnCompleteListener
                    }

                    val user = signInTask.result?.user
                    if (user == null) {
                        onOutcome(
                            EmailAuthStartOutcome.Error(
                                messageEn = "Could not complete sign-in. Please try again.",
                                messageAr = "تعذر إكمال تسجيل الدخول. يرجى المحاولة مجدداً."
                            )
                        )
                        return@addOnCompleteListener
                    }

                    user.reload().addOnCompleteListener {
                        val refreshed = auth.currentUser ?: user
                        if (refreshed.isEmailVerified) {
                            onOutcome(
                                EmailAuthStartOutcome.AlreadyVerified(
                                    email = refreshed.email ?: cleanEmail,
                                    firebaseUid = refreshed.uid,
                                    displayName = refreshed.displayName.orEmpty().trim()
                                )
                            )
                        } else {
                            // Unverified accounts must verify inbox before entering the app
                            onOutcome(
                                EmailAuthStartOutcome.VerificationEmailSent(
                                    email = refreshed.email ?: cleanEmail,
                                    firebaseUid = refreshed.uid
                                )
                            )
                        }
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to initiate Firebase Email sign-in", e)
            val (en, ar) = mapFirebaseEmailError(e)
            onOutcome(EmailAuthStartOutcome.Error(en, ar))
        }
    }

    fun checkCurrentUserVerified(onOutcome: (EmailVerifyCheckOutcome) -> Unit) {
        try {
            val auth = FirebaseAuth.getInstance()
            val user = auth.currentUser
            if (user == null) {
                onOutcome(
                    EmailVerifyCheckOutcome.Error(
                        messageEn = "Your verification session expired. Please sign in again.",
                        messageAr = "انتهت جلسة التحقق. يرجى تسجيل الدخول مجدداً."
                    )
                )
                return
            }
            user.reload().addOnCompleteListener { reloadTask ->
                if (!reloadTask.isSuccessful) {
                    val (en, ar) = mapFirebaseEmailError(reloadTask.exception)
                    onOutcome(EmailVerifyCheckOutcome.Error(en, ar))
                    return@addOnCompleteListener
                }
                val refreshed = auth.currentUser ?: user
                if (refreshed.isEmailVerified) {
                    onOutcome(
                        EmailVerifyCheckOutcome.Verified(
                            email = refreshed.email.orEmpty(),
                            firebaseUid = refreshed.uid,
                            displayName = refreshed.displayName.orEmpty().trim()
                        )
                    )
                } else {
                    onOutcome(
                        EmailVerifyCheckOutcome.NotVerifiedYet(
                            messageEn = "Email not verified yet. Open your inbox, click the verification link, then tap \"I've Verified\". And check the Spam Folder in your Gmail App.",
                            messageAr = "لم يتم تفعيل البريد الإلكتروني بعد. افتح بريدك الوارد، اضغط رابط التفعيل، ثم اضغط \"تم التفعيل\". وتحقق من مجلد الرسائل غير المرغوب فيها (Spam) في تطبيق Gmail."
                        )
                    )
                }
            }
        } catch (e: Exception) {
            val (en, ar) = mapFirebaseEmailError(e)
            onOutcome(EmailVerifyCheckOutcome.Error(en, ar))
        }
    }

    fun resendVerificationEmail(onOutcome: (EmailResendOutcome) -> Unit) {
        try {
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                onOutcome(
                    EmailResendOutcome.Error(
                        messageEn = "Verification session expired. Please return and try again.",
                        messageAr = "انتهت جلسة التحقق. يرجى العودة والمحاولة مجدداً."
                    )
                )
                return
            }
            user.sendEmailVerification().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onOutcome(EmailResendOutcome.Sent)
                } else {
                    val (en, ar) = mapFirebaseEmailError(task.exception)
                    onOutcome(EmailResendOutcome.Error(en, ar))
                }
            }
        } catch (e: Exception) {
            val (en, ar) = mapFirebaseEmailError(e)
            onOutcome(EmailResendOutcome.Error(en, ar))
        }
    }

    fun signOutFirebaseSession() {
        runCatching { FirebaseAuth.getInstance().signOut() }
    }

    private fun mapFirebaseEmailError(error: Throwable?): Pair<String, String> {
        val raw = error?.message.orEmpty().lowercase()
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            error is FirebaseAuthUserCollisionException || code == "ERROR_EMAIL_ALREADY_IN_USE" -> {
                "An account with this email already exists. Switch to Log In instead." to
                    "يوجد حساب مسجّل بهذا البريد الإلكتروني بالفعل. انتقل إلى تسجيل الدخول."
            }
            error is FirebaseAuthWeakPasswordException || code == "ERROR_WEAK_PASSWORD" -> {
                "Password is too weak. Please use at least 6 characters." to
                    "كلمة المرور ضعيفة جداً. يرجى استخدام 6 أحرف على الأقل."
            }
            error is FirebaseAuthInvalidUserException || code == "ERROR_USER_NOT_FOUND" -> {
                "No account found with this email. Try Create Account." to
                    "لا يوجد حساب مسجّل بهذا البريد الإلكتروني. يمكنك إنشاء حساب جديد."
            }
            code == "ERROR_WRONG_PASSWORD" || code == "ERROR_INVALID_CREDENTIAL" || raw.contains("supplied auth credential") -> {
                "Incorrect email or password. Please check your credentials and try again." to
                    "البريد الإلكتروني أو كلمة المرور غير صحيحة. يرجى التأكد والمحاولة مرة أخرى."
            }
            code == "ERROR_INVALID_EMAIL" || (error is FirebaseAuthInvalidCredentialsException && raw.contains("email")) -> {
                "Invalid email address format. Please check and try again." to
                    "صيغة البريد الإلكتروني غير صحيحة. يرجى التأكد والمحاولة مرة أخرى."
            }
            code == "ERROR_USER_DISABLED" -> {
                "This account has been disabled in Firebase." to
                    "تم تعطيل هذا الحساب."
            }
            code == "ERROR_OPERATION_NOT_ALLOWED" || raw.contains("not enabled") -> {
                "Email/Password sign-in is not enabled in Firebase Console yet. Enable it under Authentication → Sign-in method." to
                    "تسجيل الدخول بالبريد الإلكتروني غير مفعّل في Firebase Console بعد. فعّله من Authentication → Sign-in method."
            }
            error is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" -> {
                "Too many attempts. Please wait a moment and try again." to
                    "محاولات كثيرة جداً. يرجى الانتظار قليلاً والمحاولة مجدداً."
            }
            error is FirebaseNetworkException || raw.contains("network") || raw.contains("unable to resolve host") -> {
                "Network error. Check your internet connection and try again." to
                    "خطأ في الشبكة. تحقق من اتصالك بالإنترنت وحاول مجدداً."
            }
            else -> {
                val detail = error?.localizedMessage?.take(150)?.takeIf { it.isNotBlank() }
                    ?: "Authentication could not be completed."
                detail to "تعذر إكمال العملية: $detail"
            }
        }
    }
}
