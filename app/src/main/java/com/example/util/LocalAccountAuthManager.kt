package com.example.util

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalUserAccount(
    val username: String, // Normalized lowercase without leading '@'
    val displayName: String = "",
    val email: String = "",
    val isVerifiedOwner: Boolean = false,
    val isSaved: Boolean = false,
    val lastLoginMs: Long = 0L
) {
    val handle: String get() = "@$username"
    val effectiveDisplayName: String
        get() = when {
            displayName.isNotBlank() -> displayName.trim()
            isVerifiedOwner -> "Mahmoud"
            else -> username
        }
}

data class SavedLoginEntry(
    val username: String,
    val displayName: String = "",
    val email: String = "",
    val isVerifiedOwner: Boolean,
    val savedAtMs: Long,
    val token: String
) {
    val handle: String get() = "@$username"
    val effectiveDisplayName: String
        get() = when {
            displayName.isNotBlank() -> displayName.trim()
            isVerifiedOwner -> "Mahmoud"
            else -> username
        }
}

sealed class LocalAuthResult {
    data class Success(
        val account: LocalUserAccount,
        val shouldPromptSave: Boolean
    ) : LocalAuthResult()

    data class Suspended(val username: String) : LocalAuthResult()

    data class Error(
        val messageEn: String,
        val messageAr: String
    ) : LocalAuthResult()
}

/**
 * Local session, @username uniqueness & saved-login manager paired with real Firebase Email & Password auth:
 * - Mandatory Display Name + Firebase-verified Email Address on Create Account
 * - Case-insensitive @username uniqueness enforcement across accounts
 * - Per-user salted PBKDF2-HMAC-SHA256 password hashing (no plaintext passwords stored)
 * - Reserved @hooda Verified Owner account verification
 * - @1234 suspended account blocking
 * - Persistent auto-login session storage across force-closes
 * - Instagram-style saved logins populated ONLY when a user logs in and taps "Save"
 */
class LocalAccountAuthManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getActiveSession(): LocalUserAccount? {
        val rawUsername = prefs.getString(KEY_ACTIVE_USERNAME, null)?.trim().orEmpty()
        if (rawUsername.isBlank()) return null
        val norm = normalizeUsername(rawUsername)
        if (isBannedUsername(norm)) {
            clearActiveSession()
            return null
        }
        val isOwner = norm == OWNER_USERNAME && prefs.getBoolean(KEY_ACTIVE_IS_OWNER, false)
        val storedRecordName = readUsersMap()[norm]?.optString("displayName", "")?.trim().orEmpty()
        val displayName = prefs.getString(KEY_ACTIVE_DISPLAY_NAME, null)?.trim().orEmpty()
            .ifBlank { storedRecordName }
            .ifBlank { if (isOwner) "Mahmoud" else norm }
        val email = prefs.getString(KEY_ACTIVE_EMAIL, null)?.trim().orEmpty()
        val lastLogin = prefs.getLong(KEY_ACTIVE_LAST_LOGIN_MS, 0L)
        return LocalUserAccount(
            username = norm,
            displayName = displayName,
            email = email,
            isVerifiedOwner = isOwner,
            isSaved = isAccountSaved(norm),
            lastLoginMs = lastLogin
        )
    }

    fun getSavedLogins(): List<SavedLoginEntry> {
        val raw = prefs.getString(KEY_SAVED_LOGINS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<SavedLoginEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val user = normalizeUsername(obj.optString("username", ""))
                val token = obj.optString("token", "")
                if (user.isBlank() || token.isBlank() || isBannedUsername(user)) continue
                val isOwner = user == OWNER_USERNAME && obj.optBoolean("isVerifiedOwner", false)
                val displayName = obj.optString("displayName", "").trim()
                    .ifBlank { if (isOwner) "Mahmoud" else user }
                val email = obj.optString("email", "").trim()
                result += SavedLoginEntry(
                    username = user,
                    displayName = displayName,
                    email = email,
                    isVerifiedOwner = isOwner,
                    savedAtMs = obj.optLong("savedAtMs", 0L),
                    token = token
                )
            }
            result.sortedByDescending { it.savedAtMs }
        }.getOrDefault(emptyList())
    }

    fun isAccountSaved(rawUsername: String): Boolean {
        val norm = normalizeUsername(rawUsername)
        if (norm.isBlank()) return false
        return getSavedLogins().any { it.username == norm }
    }

    fun findEmailForUsername(rawUsername: String): String? {
        val norm = normalizeUsername(rawUsername)
        if (norm.isBlank()) return null
        val record = readUsersMap()[norm] ?: return null
        return record.optString("email", "").trim().takeIf { it.isNotBlank() }
    }

    fun findUsernameByEmail(rawEmail: String): String? {
        val cleanEmail = FirebaseEmailAuthHelper.normalizeEmail(rawEmail)
        if (cleanEmail.isBlank()) return null
        return readUsersMap().entries
            .firstOrNull { (_, obj) ->
                FirebaseEmailAuthHelper.normalizeEmail(obj.optString("email", "")) == cleanEmail
            }?.key
    }

    fun findDisplayNameByEmail(rawEmail: String): String? {
        val cleanEmail = FirebaseEmailAuthHelper.normalizeEmail(rawEmail)
        if (cleanEmail.isBlank()) return null
        return readUsersMap().values
            .firstOrNull { obj ->
                FirebaseEmailAuthHelper.normalizeEmail(obj.optString("email", "")) == cleanEmail
            }?.optString("displayName", "")?.trim()?.takeIf { it.isNotBlank() }
    }

    /**
     * Validates Create Account inputs BEFORE calling Firebase createUserWithEmailAndPassword.
     * Returns null when valid, or a LocalAuthResult (Suspended / Error) describing the issue.
     */
    fun validateNewAccountDraft(
        rawDisplayName: String,
        rawEmail: String,
        rawUsername: String,
        password: String
    ): LocalAuthResult? {
        val norm = normalizeUsername(rawUsername)
        if (isBannedUsername(norm)) {
            return LocalAuthResult.Suspended(norm)
        }
        val cleanName = rawDisplayName.trim()
        if (cleanName.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Please enter your Display Name (required).",
                messageAr = "يرجى إدخال اسم العرض (حقل إلزامي)."
            )
        }
        if (cleanName.length < 2) {
            return LocalAuthResult.Error(
                messageEn = "Display Name must be at least 2 characters.",
                messageAr = "يجب أن يتكون اسم العرض من حرفين على الأقل."
            )
        }
        val cleanEmail = FirebaseEmailAuthHelper.normalizeEmail(rawEmail)
        if (!FirebaseEmailAuthHelper.isValidEmail(cleanEmail)) {
            return LocalAuthResult.Error(
                messageEn = "Please enter a valid email address.",
                messageAr = "يرجى إدخال بريد إلكتروني صحيح."
            )
        }
        if (!isValidUsernameFormat(norm)) {
            return LocalAuthResult.Error(
                messageEn = "Use 3–24 characters: letters, numbers, dots, or underscores.",
                messageAr = "استخدم من 3 إلى 24 حرفاً: أحرف إنجليزية، أرقام، نقطة، أو شرطة سفلية."
            )
        }
        if (isReservedOwnerUsername(norm)) {
            return LocalAuthResult.Error(
                messageEn = "@hooda is reserved for the Verified Owner. Switch to Log In instead.",
                messageAr = "اسم المستخدم @hooda محجوز للمالك الموثّق. يرجى تسجيل الدخول بدلاً من ذلك."
            )
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return LocalAuthResult.Error(
                messageEn = "Password must be at least $MIN_PASSWORD_LENGTH characters.",
                messageAr = "يجب أن تتكون كلمة المرور من $MIN_PASSWORD_LENGTH أحرف على الأقل."
            )
        }
        val users = readUsersMap()
        if (users.containsKey(norm)) {
            return LocalAuthResult.Error(
                messageEn = "@$norm is already taken. Choose another @username.",
                messageAr = "اسم المستخدم @$norm مستخدم بالفعل. اختر اسماً آخر."
            )
        }
        if (users.values.any { FirebaseEmailAuthHelper.normalizeEmail(it.optString("email", "")) == cleanEmail }) {
            return LocalAuthResult.Error(
                messageEn = "This email is already linked to an account. Switch to Log In instead.",
                messageAr = "هذا البريد الإلكتروني مرتبط بحساب بالفعل. انتقل إلى تسجيل الدخول."
            )
        }
        return null
    }

    /**
     * Called strictly AFTER Firebase confirms currentUser.isEmailVerified == true.
     * Creates or refreshes the local profile and persists the active session.
     */
    fun upsertVerifiedFirebaseAccount(
        rawEmail: String,
        preferredUsername: String = "",
        displayName: String = "",
        password: String = ""
    ): LocalAuthResult {
        val cleanEmail = FirebaseEmailAuthHelper.normalizeEmail(rawEmail)
        if (cleanEmail.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Verified email could not be determined.",
                messageAr = "تعذر التحقق من البريد الإلكتروني."
            )
        }
        val users = readUsersMap()
        val existingEntry = users.entries.firstOrNull { (_, obj) ->
            FirebaseEmailAuthHelper.normalizeEmail(obj.optString("email", "")) == cleanEmail
        }

        val resolvedUsername = when {
            existingEntry != null -> existingEntry.key
            preferredUsername.isNotBlank() -> normalizeUsername(preferredUsername)
            else -> deriveUniqueUsernameFromEmail(cleanEmail, users)
        }

        if (isBannedUsername(resolvedUsername)) {
            return LocalAuthResult.Suspended(resolvedUsername)
        }
        if (isReservedOwnerUsername(resolvedUsername) && existingEntry == null) {
            return LocalAuthResult.Error(
                messageEn = "@hooda is reserved for the Verified Owner. Switch to Log In instead.",
                messageAr = "اسم المستخدم @hooda محجوز للمالك الموثّق. يرجى تسجيل الدخول بدلاً من ذلك."
            )
        }
        if (!isValidUsernameFormat(resolvedUsername)) {
            return LocalAuthResult.Error(
                messageEn = "Use 3–24 characters: letters, numbers, dots, or underscores.",
                messageAr = "استخدم من 3 إلى 24 حرفاً: أحرف إنجليزية، أرقام، نقطة، أو شرطة سفلية."
            )
        }

        val cleanName = displayName.trim()
            .ifBlank { existingEntry?.value?.optString("displayName", "")?.trim().orEmpty() }
            .ifBlank { resolvedUsername }
        val now = System.currentTimeMillis()
        val existingObj = existingEntry?.value ?: JSONObject()

        val recordObj = JSONObject(existingObj.toString()).apply {
            put("username", resolvedUsername)
            put("displayName", cleanName)
            put("email", cleanEmail)
            put("isVerifiedOwner", false)
            put("emailVerified", true)
            if (existingEntry == null) put("createdAtMs", now)
            if (password.isNotBlank()) {
                val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
                put("salt", encodeBase64(salt))
                put("passwordHash", hashPasswordPbkdf2(password, salt))
            }
        }
        users[resolvedUsername] = recordObj
        writeUsersMap(users)

        val alreadySaved = isAccountSaved(resolvedUsername)
        val account = LocalUserAccount(
            username = resolvedUsername,
            displayName = cleanName,
            email = cleanEmail,
            isVerifiedOwner = false,
            isSaved = alreadySaved,
            lastLoginMs = now
        )
        persistActiveSession(account)
        return LocalAuthResult.Success(account = account, shouldPromptSave = !alreadySaved)
    }

    /**
     * Handles the reserved @hooda Verified Owner login (and preserves or updates the Owner's Display Name).
     */
    fun loginOwner(password: String, displayNameOverride: String = ""): LocalAuthResult {
        if (password.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Please enter your password.",
                messageAr = "يرجى إدخال كلمة المرور."
            )
        }
        return if (verifyOwnerPassword(password)) {
            val now = System.currentTimeMillis()
            val users = readUsersMap()
            val existingOwnerObj = users[OWNER_USERNAME]
            val cleanOverride = displayNameOverride.trim().take(MAX_DISPLAY_NAME_LENGTH)
            val resolvedName = cleanOverride
                .ifBlank { existingOwnerObj?.optString("displayName", "")?.trim().orEmpty() }
                .ifBlank { "Mahmoud" }

            if (cleanOverride.length >= 2) {
                val updatedObj = (existingOwnerObj?.let { JSONObject(it.toString()) } ?: JSONObject()).apply {
                    put("username", OWNER_USERNAME)
                    put("displayName", resolvedName)
                    put("email", "owner@rabbitai.app")
                    put("isVerifiedOwner", true)
                }
                users[OWNER_USERNAME] = updatedObj
                writeUsersMap(users)
                val refreshedSaved = getSavedLogins().map { entry ->
                    if (entry.username == OWNER_USERNAME) entry.copy(displayName = resolvedName) else entry
                }
                writeSavedLogins(refreshedSaved)
            }

            val alreadySaved = isAccountSaved(OWNER_USERNAME)
            val account = LocalUserAccount(
                username = OWNER_USERNAME,
                displayName = resolvedName,
                email = "owner@rabbitai.app",
                isVerifiedOwner = true,
                isSaved = alreadySaved,
                lastLoginMs = now
            )
            persistActiveSession(account)
            LocalAuthResult.Success(account = account, shouldPromptSave = !alreadySaved)
        } else {
            LocalAuthResult.Error(
                messageEn = "Incorrect password for @hooda.",
                messageAr = "كلمة المرور غير صحيحة لحساب @hooda."
            )
        }
    }

    /**
     * Updates the Display Name for the currently signed-in account and syncs it to
     * active session preferences, local user records, and saved logins.
     */
    fun updateActiveDisplayName(rawDisplayName: String): LocalUserAccount? {
        val current = getActiveSession() ?: return null
        val cleanName = rawDisplayName.trim().take(MAX_DISPLAY_NAME_LENGTH)
        if (cleanName.length < 2) return null

        val norm = normalizeUsername(current.username)
        val users = readUsersMap()
        val existingObj = users[norm]
        val updatedObj = (existingObj?.let { JSONObject(it.toString()) } ?: JSONObject()).apply {
            put("username", norm)
            put("email", current.email)
            put("isVerifiedOwner", current.isVerifiedOwner)
            put("displayName", cleanName)
        }
        users[norm] = updatedObj
        writeUsersMap(users)

        val saved = getSavedLogins()
        if (saved.any { it.username == norm }) {
            writeSavedLogins(saved.map { entry ->
                if (entry.username == norm) entry.copy(displayName = cleanName) else entry
            })
        }

        val updatedAccount = current.copy(displayName = cleanName)
        persistActiveSession(updatedAccount)
        return updatedAccount
    }

    fun saveLoginFor(account: LocalUserAccount): SavedLoginEntry {
        val norm = normalizeUsername(account.username)
        val tokenBytes = ByteArray(TOKEN_BYTES).also { secureRandom.nextBytes(it) }
        val token = encodeBase64(tokenBytes)
        val tokenHash = sha256Base64(token)
        val now = System.currentTimeMillis()

        val tokenHashes = readSavedTokenHashes()
        tokenHashes[norm] = tokenHash
        writeSavedTokenHashes(tokenHashes)

        val updated = getSavedLogins().filterNot { it.username == norm }.toMutableList()
        val entry = SavedLoginEntry(
            username = norm,
            displayName = account.effectiveDisplayName,
            email = account.email,
            isVerifiedOwner = norm == OWNER_USERNAME && account.isVerifiedOwner,
            savedAtMs = now,
            token = token
        )
        updated.add(0, entry)
        writeSavedLogins(updated)
        return entry
    }

    fun loginWithSavedAccount(rawUsername: String): LocalAuthResult {
        val norm = normalizeUsername(rawUsername)
        if (isBannedUsername(norm)) {
            return LocalAuthResult.Suspended(norm)
        }
        val entry = getSavedLogins().firstOrNull { it.username == norm }
            ?: return LocalAuthResult.Error(
                messageEn = "Saved login is no longer available.",
                messageAr = "بيانات الدخول المحفوظة غير متاحة."
            )
        val expectedHash = readSavedTokenHashes()[norm].orEmpty()
        val computedHash = sha256Base64(entry.token)
        if (expectedHash.isBlank() || !constantTimeEquals(computedHash, expectedHash)) {
            removeSavedLogin(norm)
            return LocalAuthResult.Error(
                messageEn = "Saved login expired. Please sign in again.",
                messageAr = "انتهت صلاحية الدخول المحفوظ. يرجى تسجيل الدخول مجدداً."
            )
        }

        val now = System.currentTimeMillis()
        val account = LocalUserAccount(
            username = norm,
            displayName = entry.effectiveDisplayName,
            email = entry.email,
            isVerifiedOwner = norm == OWNER_USERNAME && entry.isVerifiedOwner,
            isSaved = true,
            lastLoginMs = now
        )
        val refreshed = getSavedLogins().map {
            if (it.username == norm) it.copy(savedAtMs = now) else it
        }
        writeSavedLogins(refreshed)
        persistActiveSession(account)
        return LocalAuthResult.Success(account = account, shouldPromptSave = false)
    }

    fun removeSavedLogin(rawUsername: String) {
        val norm = normalizeUsername(rawUsername)
        val remaining = getSavedLogins().filterNot { it.username == norm }
        writeSavedLogins(remaining)
        val hashes = readSavedTokenHashes()
        hashes.remove(norm)
        writeSavedTokenHashes(hashes)
    }

    fun clearActiveSession() {
        prefs.edit()
            .remove(KEY_ACTIVE_USERNAME)
            .remove(KEY_ACTIVE_DISPLAY_NAME)
            .remove(KEY_ACTIVE_EMAIL)
            .remove(KEY_ACTIVE_IS_OWNER)
            .remove(KEY_ACTIVE_LAST_LOGIN_MS)
            .apply()
    }

    private fun deriveUniqueUsernameFromEmail(
        cleanEmail: String,
        users: Map<String, JSONObject>
    ): String {
        val baseRaw = cleanEmail.substringBefore('@')
            .lowercase()
            .replace(Regex("[^a-z0-9_.]"), "")
            .take(18)
            .ifBlank { "member" }
        val base = if (baseRaw.length < 3) "${baseRaw}ai" else baseRaw
        if (!users.containsKey(base) && !isReservedOwnerUsername(base) && !isBannedUsername(base)) {
            return base
        }
        var suffix = 2
        while (suffix < 9999) {
            val candidate = "${base.take(18)}$suffix"
            if (!users.containsKey(candidate) && !isReservedOwnerUsername(candidate) && !isBannedUsername(candidate)) {
                return candidate
            }
            suffix++
        }
        return "user_${System.currentTimeMillis() % 100000}"
    }

    private fun persistActiveSession(account: LocalUserAccount) {
        prefs.edit()
            .putString(KEY_ACTIVE_USERNAME, account.username)
            .putString(KEY_ACTIVE_DISPLAY_NAME, account.effectiveDisplayName)
            .putString(KEY_ACTIVE_EMAIL, account.email)
            .putBoolean(KEY_ACTIVE_IS_OWNER, account.isVerifiedOwner)
            .putLong(KEY_ACTIVE_LAST_LOGIN_MS, account.lastLoginMs)
            .apply()
    }

    private fun readUsersMap(): MutableMap<String, JSONObject> {
        val raw = prefs.getString(KEY_USERS_JSON, null) ?: return mutableMapOf()
        return runCatching {
            val root = JSONObject(raw)
            val map = mutableMapOf<String, JSONObject>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = normalizeUsername(keys.next())
                val obj = root.optJSONObject(key) ?: continue
                map[key] = obj
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun writeUsersMap(users: Map<String, JSONObject>) {
        val root = JSONObject()
        users.forEach { (key, obj) -> root.put(key, obj) }
        prefs.edit().putString(KEY_USERS_JSON, root.toString()).apply()
    }

    private fun readSavedTokenHashes(): MutableMap<String, String> {
        val raw = prefs.getString(KEY_SAVED_TOKEN_HASHES_JSON, null) ?: return mutableMapOf()
        return runCatching {
            val root = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = normalizeUsername(keys.next())
                map[key] = root.optString(key, "")
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun writeSavedTokenHashes(hashes: Map<String, String>) {
        val root = JSONObject()
        hashes.forEach { (key, value) -> root.put(key, value) }
        prefs.edit().putString(KEY_SAVED_TOKEN_HASHES_JSON, root.toString()).apply()
    }

    private fun writeSavedLogins(entries: List<SavedLoginEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("username", entry.username)
                    put("displayName", entry.effectiveDisplayName)
                    put("email", entry.email)
                    put("isVerifiedOwner", entry.isVerifiedOwner)
                    put("savedAtMs", entry.savedAtMs)
                    put("token", entry.token)
                }
            )
        }
        prefs.edit().putString(KEY_SAVED_LOGINS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "rabbit_local_auth_prefs"
        private const val KEY_USERS_JSON = "users_json"
        private const val KEY_ACTIVE_USERNAME = "active_username"
        private const val KEY_ACTIVE_DISPLAY_NAME = "active_display_name"
        private const val KEY_ACTIVE_EMAIL = "active_email"
        private const val KEY_ACTIVE_IS_OWNER = "active_is_owner"
        private const val KEY_ACTIVE_LAST_LOGIN_MS = "active_last_login_ms"
        private const val KEY_SAVED_LOGINS_JSON = "saved_logins_json"
        private const val KEY_SAVED_TOKEN_HASHES_JSON = "saved_token_hashes_json"

        const val OWNER_USERNAME = "hooda"
        const val BANNED_USERNAME = "1234"
        const val MIN_PASSWORD_LENGTH = 6
        const val MAX_DISPLAY_NAME_LENGTH = 32

        private const val SALT_BYTES = 16
        private const val TOKEN_BYTES = 32
        private const val PBKDF2_ITERATIONS = 12_000
        private const val PBKDF2_KEY_BITS = 256

        // Domain-salted PBKDF2-HMAC-SHA256 digest for the reserved @hooda Verified Owner account
        private const val OWNER_SALT = "rabbit-ai-owner-hooda-v3"
        private const val OWNER_PASSWORD_HASH_B64 = "iGU+3+4YSryX3ubBKQbJ8L43PGSrJzP6Xe1wMWH8Uzg="

        private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,24}$")
        private val secureRandom = SecureRandom()

        fun normalizeUsername(raw: String): String {
            return raw.trim()
                .trimStart('@')
                .trim()
                .lowercase()
        }

        fun isValidUsernameFormat(normalized: String): Boolean {
            return USERNAME_REGEX.matches(normalized)
        }

        fun isBannedUsername(raw: String): Boolean {
            return normalizeUsername(raw) == BANNED_USERNAME
        }

        fun isReservedOwnerUsername(raw: String): Boolean {
            return normalizeUsername(raw) == OWNER_USERNAME
        }

        fun verifyOwnerPassword(password: String): Boolean {
            if (password.isEmpty()) return false
            val computed = hashPasswordPbkdf2(password, OWNER_SALT.toByteArray(Charsets.UTF_8))
            return constantTimeEquals(computed, OWNER_PASSWORD_HASH_B64)
        }

        fun hashPasswordPbkdf2(password: String, salt: ByteArray): String {
            val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val bytes = factory.generateSecret(spec).encoded
            return encodeBase64(bytes)
        }

        fun sha256Base64(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return encodeBase64(digest)
        }

        private fun constantTimeEquals(a: String, b: String): Boolean {
            return MessageDigest.isEqual(
                a.toByteArray(Charsets.UTF_8),
                b.toByteArray(Charsets.UTF_8)
            )
        }

        private fun encodeBase64(bytes: ByteArray): String {
            return Base64.getEncoder().encodeToString(bytes)
        }

        private fun decodeBase64(b64: String): ByteArray {
            if (b64.isBlank()) return ByteArray(0)
            return runCatching { Base64.getDecoder().decode(b64) }.getOrDefault(ByteArray(0))
        }
    }
}
