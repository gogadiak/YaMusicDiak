package com.korenskoy.yandexmusic.data.account

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.korenskoy.yandexmusic.data.repository.AuthRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One account on the device: it survives the update, and signing out leaves no token behind. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AccountStorageTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()

    // Robolectric has no Android Keystore: the app keeps the account in its plain file, as on a device with a broken one
    private val stored = app.getSharedPreferences("auth_prefs_fallback", Context.MODE_PRIVATE)

    /** What 1.0.4 leaves on the device, with a second account once added there. */
    private fun savedByTheVersionBefore() = stored.edit(commit = true) {
        putString("yandex_token", "token-now")
        putString("active_account_uid", "7")
        putString(
            "accounts_list_json",
            """[{"uid":"5","login":"old","token":"token-old","lastActiveTimestamp":900},
                {"uid":"7","login":"driver","displayName":"Георгий","token":"token-now","lastActiveTimestamp":100,"hasPlus":true,"plusCheckedAt":50}]"""
        )
    }

    private fun everythingStored() = stored.all.values.joinToString()

    @Test
    fun whoWasSignedInStaysSignedInAfterTheUpdate() {
        savedByTheVersionBefore()
        val auth = AuthRepositoryImpl(app)
        assertEquals("token-now", auth.getToken())
        assertEquals("7", auth.getActiveAccount()?.uid)
        assertTrue(auth.getActiveAccount()?.hasPlus == true)
        assertTrue(runBlocking { auth.isAuthorized().first() })
    }

    @Test
    fun signingOutLeavesNoTokenAndNoOtherAccountComesUp() {
        savedByTheVersionBefore()
        val auth = AuthRepositoryImpl(app)
        auth.clearToken()
        assertNull(auth.getToken())
        assertFalse(runBlocking { auth.isAuthorized().first() })
        assertFalse(everythingStored(), "token" in everythingStored())
        assertNull("nor after a restart", AuthRepositoryImpl(app).getToken())
    }

    @Test
    fun theServersAnswerAfterSignInIsKept() {
        val auth = AuthRepositoryImpl(app)
        auth.saveToken("t1")
        val provisional = auth.getActiveAccount()!!
        assertFalse(provisional.hasRealUid)
        auth.saveOrUpdateAccount(provisional.copy(uid = "7", login = "driver", hasPlus = true, plusCheckedAt = 10))
        val restarted = AuthRepositoryImpl(app).getActiveAccount()!!
        assertEquals("7", restarted.uid)
        assertTrue(restarted.hasPlus)
    }

    @Test
    fun aLateAnswerDoesNotSignInWhoHasLeft() {
        val auth = AuthRepositoryImpl(app)
        auth.saveToken("t1")
        val leaving = auth.getActiveAccount()!!
        auth.clearToken()
        auth.saveOrUpdateAccount(leaving.copy(uid = "7", login = "driver"))
        assertNull(auth.getToken())
    }
}
