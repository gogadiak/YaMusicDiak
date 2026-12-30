package com.korenskoy.yandexmusic.data.player

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.0.5: another app cannot open this one with a search of its own and have it play. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StartedFromOutsideTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()

    private fun answersTo(intent: Intent) =
        app.packageManager.queryIntentActivities(intent.setPackage(app.packageName), 0).map { it.activityInfo.name.substringAfterLast('.') }

    @Test
    fun aSearchFromAnotherAppFindsNobodyHere() =
        assertEquals(emptyList<String>(), answersTo(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)))

    @Test
    fun theLauncherStillOpensTheApp() =
        assertEquals(listOf("MainActivity"), answersTo(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)))
}
