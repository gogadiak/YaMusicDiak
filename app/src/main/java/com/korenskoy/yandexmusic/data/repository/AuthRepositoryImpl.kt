package com.korenskoy.yandexmusic.data.repository

import android.util.Log
import androidx.core.content.edit
import android.content.Context
import android.content.SharedPreferences
import com.korenskoy.yandexmusic.data.security.KeystoreStringPreferences
import com.korenskoy.yandexmusic.domain.model.UserAccount
import com.korenskoy.yandexmusic.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * The account is stored as a list of one: up to 1.0.4 the app could hold several, and whoever was signed in then
 * stays signed in.
 */
class AuthRepositoryImpl @Inject constructor(
    context: Context
) : AuthRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val sharedPreferences: SharedPreferences = createSecurePreferences(context)

    private fun createSecurePreferences(context: Context): SharedPreferences {
        val plain = context.getSharedPreferences(FALLBACK_PREFS_FILE, Context.MODE_PRIVATE)
        val secure = try {
            KeystoreStringPreferences(context, SECURE_PREFS_FILE, KEYSTORE_ALIAS)
        } catch (e: Exception) {
            // The Keystore is broken on this device: plain storage is all there is
            Log.e("AuthRepository", "Unexpected error", e)
            return plain
        }
        takeOverPlain(plain, secure)
        return secure
    }

    /** The Keystore works again after a time without it: the account moves over, and only then leaves the plain file. */
    private fun takeOverPlain(plain: SharedPreferences, secure: SharedPreferences) {
        if (KEYS.any { secure.contains(it) }) return
        val values = KEYS.mapNotNull { key -> plain.getString(key, null)?.let { key to it } }
        if (values.isEmpty()) return
        secure.edit(commit = true) { values.forEach { (key, value) -> putString(key, value) } }
        if (values.all { (key, value) -> secure.getString(key, null) == value }) plain.edit(commit = true) { clear() }
    }

    private val _activeAccount = MutableStateFlow(savedAccount())
    override val activeAccount: StateFlow<UserAccount?> = _activeAccount.asStateFlow()

    private val _isAuthorized = MutableStateFlow(_activeAccount.value != null)
    override fun isAuthorized(): Flow<Boolean> = _isAuthorized.asStateFlow()

    private fun savedAccount(): UserAccount? {
        val raw = sharedPreferences.getString(KEY_ACCOUNTS_JSON, null) ?: return null
        val accounts = try {
            json.decodeFromString<List<UserAccount>>(raw).filter { it.token.isNotEmpty() }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Unexpected error", e)
            return null
        }
        val activeUid = sharedPreferences.getString(KEY_ACTIVE_UID, null)
        return accounts.firstOrNull { it.uid == activeUid } ?: accounts.maxByOrNull { it.lastActiveTimestamp }
    }

    override fun getActiveAccount(): UserAccount? = _activeAccount.value

    override fun getToken(): String? = _activeAccount.value?.token

    @Synchronized
    override fun saveToken(token: String) {
        if (token.isBlank() || token == getToken()) return
        // A provisional account until the server says who this is
        keep(UserAccount(uid = "temp_${System.currentTimeMillis()}", displayName = "Яндекс Аккаунт", token = token))
    }

    @Synchronized
    override fun saveOrUpdateAccount(account: UserAccount) {
        val current = _activeAccount.value?.takeIf { it.token == account.token } ?: return
        keep(
            account.copy(
                login = account.login.ifBlank { current.login },
                displayName = account.displayName.ifBlank { current.displayName },
                avatarUrl = account.avatarUrl ?: current.avatarUrl,
                // The fresher word about Plus wins: an expired Plus clears, and an answer that knows nothing about
                // Plus does not take back what the server said
                hasPlus = if (account.plusCheckedAt >= current.plusCheckedAt) account.hasPlus else current.hasPlus,
                plusCheckedAt = maxOf(account.plusCheckedAt, current.plusCheckedAt)
            )
        )
    }

    private fun keep(account: UserAccount) {
        try {
            sharedPreferences.edit {
                clear()
                putString(KEY_ACCOUNTS_JSON, json.encodeToString(listOf(account)))
                putString(KEY_ACTIVE_UID, account.uid)
            }
        } catch (e: Exception) {
            // The Keystore refused: the account works until the app closes
            Log.e("AuthRepository", "Account not saved", e)
        }
        _activeAccount.value = account
        _isAuthorized.value = true
    }

    @Synchronized
    override fun clearToken() {
        sharedPreferences.edit { clear() }
        _activeAccount.value = null
        _isAuthorized.value = false
    }

    private companion object {
        const val KEY_ACCOUNTS_JSON = "accounts_list_json"
        const val KEY_ACTIVE_UID = "active_account_uid"
        val KEYS = listOf(KEY_ACCOUNTS_JSON, KEY_ACTIVE_UID)

        const val SECURE_PREFS_FILE = "auth_secure"
        const val KEYSTORE_ALIAS = "yandex_music_lite_auth"
        const val FALLBACK_PREFS_FILE = "auth_prefs_fallback"
    }
}
