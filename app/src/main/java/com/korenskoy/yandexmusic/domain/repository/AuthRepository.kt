package com.korenskoy.yandexmusic.domain.repository

import com.korenskoy.yandexmusic.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Who is signed in: one account at a time. */
interface AuthRepository {
    val activeAccount: StateFlow<UserAccount?>
    fun getActiveAccount(): UserAccount?
    fun getToken(): String?
    fun isAuthorized(): Flow<Boolean>

    /** Signs in: what the server says about the account comes later, with [saveOrUpdateAccount]. */
    fun saveToken(token: String)

    /** What the server said about the account signed in. An answer about one already left is dropped. */
    fun saveOrUpdateAccount(account: UserAccount)

    /** Signs out: no token stays on the device. */
    fun clearToken()
}
