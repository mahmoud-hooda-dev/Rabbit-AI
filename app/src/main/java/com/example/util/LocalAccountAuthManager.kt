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
    val isVerifiedOwner: Boolean = false,
    val isSaved: Boolean = false,
    val lastLoginMs: Long = 0L
) {
    val handle: String get() = "@$username"
}

data class SavedLoginEntry(
    val username: String,
    val isVerifiedOwner: Boolean,
    val savedAtMs: Long,
    val token: String
) {
    val handle: String get() = "@$username"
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
 * Local username-and-password authentication engine with:
 * - Per-user salted PBKDF2-HMAC-SHA256 password hashing (no plaintext passwords stored)
 * - Case-insensitive uniqueness enforcement across accounts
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
        val lastLogin = prefs.getLong(KEY_ACTIVE_LAST_LOGIN_MS, 0L)
        return LocalUserAccount(
            username = norm,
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
                result += SavedLoginEntry(
                    username = user,
                    isVerifiedOwner = user == OWNER_USERNAME && obj.optBoolean("isVerifiedOwner", false),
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

    fun createAccount(rawUsername: String, password: String): LocalAuthResult {
        val norm = normalizeUsername(rawUsername)
        if (isBannedUsername(norm)) {
            return LocalAuthResult.Suspended(norm)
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

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = hashPasswordPbkdf2(password, salt)
        val now = System.currentTimeMillis()
        users[norm] = JSONObject().apply {
            put("username", norm)
            put("salt", encodeBase64(salt))
            put("passwordHash", hash)
            put("isVerifiedOwner", false)
            put("createdAtMs", now)
        }
        writeUsersMap(users)

        val account = LocalUserAccount(
            username = norm,
            isVerifiedOwner = false,
            isSaved = false,
            lastLoginMs = now
        )
        persistActiveSession(account)
        return LocalAuthResult.Success(account = account, shouldPromptSave = true)
    }

    fun login(rawUsername: String, password: String): LocalAuthResult {
        val norm = normalizeUsername(rawUsername)
        if (isBannedUsername(norm)) {
            return LocalAuthResult.Suspended(norm)
        }
        if (norm.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Please enter your @username.",
                messageAr = "يرجى إدخال اسم المستخدم."
            )
        }
        if (password.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Please enter your password.",
                messageAr = "يرجى إدخال كلمة المرور."
            )
        }

        // Reserved Verified Owner login (@hooda)
        if (isReservedOwnerUsername(norm)) {
            return if (verifyOwnerPassword(password)) {
                val now = System.currentTimeMillis()
                val alreadySaved = isAccountSaved(OWNER_USERNAME)
                val account = LocalUserAccount(
                    username = OWNER_USERNAME,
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

        val users = readUsersMap()
        val record = users[norm]
            ?: return LocalAuthResult.Error(
                messageEn = "No account found for @$norm. Try Create Account.",
                messageAr = "لا يوجد حساب باسم @$norm. يمكنك إنشاء حساب جديد."
            )

        val salt = decodeBase64(record.optString("salt", ""))
        val storedHash = record.optString("passwordHash", "")
        if (salt.isEmpty() || storedHash.isBlank()) {
            return LocalAuthResult.Error(
                messageEn = "Account credentials could not be verified.",
                messageAr = "تعذر التحقق من بيانات الحساب."
            )
        }
        val computedHash = hashPasswordPbkdf2(password, salt)
        if (!constantTimeEquals(computedHash, storedHash)) {
            return LocalAuthResult.Error(
                messageEn = "Incorrect password for @$norm.",
                messageAr = "كلمة المرور غير صحيحة لحساب @$norm."
            )
        }

        val now = System.currentTimeMillis()
        val alreadySaved = isAccountSaved(norm)
        val account = LocalUserAccount(
            username = norm,
            isVerifiedOwner = false,
            isSaved = alreadySaved,
            lastLoginMs = now
        )
        persistActiveSession(account)
        return LocalAuthResult.Success(account = account, shouldPromptSave = !alreadySaved)
    }

    fun saveLoginFor(account: LocalUserAccount): SavedLoginEntry {
        val norm = normalizeUsername(account.username)
        val tokenBytes = ByteArray(TOKEN_BYTES).also { secureRandom.nextBytes(it) }
        val token = encodeBase64(tokenBytes)
        val tokenHash = sha256Base64(token)
        val now = System.currentTimeMillis()

        // Store token hash for verification on one-tap saved login
        val tokenHashes = readSavedTokenHashes()
        tokenHashes[norm] = tokenHash
        writeSavedTokenHashes(tokenHashes)

        val updated = getSavedLogins().filterNot { it.username == norm }.toMutableList()
        val entry = SavedLoginEntry(
            username = norm,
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
            isVerifiedOwner = norm == OWNER_USERNAME && entry.isVerifiedOwner,
            isSaved = true,
            lastLoginMs = now
        )
        // Refresh recency ordering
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
            .remove(KEY_ACTIVE_IS_OWNER)
            .remove(KEY_ACTIVE_LAST_LOGIN_MS)
            .apply()
    }

    private fun persistActiveSession(account: LocalUserAccount) {
        prefs.edit()
            .putString(KEY_ACTIVE_USERNAME, account.username)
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
        private const val KEY_ACTIVE_IS_OWNER = "active_is_owner"
        private const val KEY_ACTIVE_LAST_LOGIN_MS = "active_last_login_ms"
        private const val KEY_SAVED_LOGINS_JSON = "saved_logins_json"
        private const val KEY_SAVED_TOKEN_HASHES_JSON = "saved_token_hashes_json"

        const val OWNER_USERNAME = "hooda"
        const val BANNED_USERNAME = "1234"
        const val MIN_PASSWORD_LENGTH = 4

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
