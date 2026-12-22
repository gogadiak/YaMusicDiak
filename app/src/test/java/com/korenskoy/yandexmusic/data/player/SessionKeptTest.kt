package com.korenskoy.yandexmusic.data.player

import android.app.Application
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import com.korenskoy.yandexmusic.domain.model.RepeatMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** What the listener set comes back after the car was switched off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class SessionKeptTest {
    private val world = PlaybackWorld()

    @Test
    fun repeatIsKept() = runBlocking {
        world.putOnDevice("d1")
        val before = world.startApp()
        onMain {
            before.setRepeatMode(RepeatMode.ONE)
            before.playTrack("d1", listOf(world.track("d1")), PlaylistSource.LIBRARY)
        }
        world.savedSession { it.currentTrackId == "d1" }

        assertEquals(RepeatMode.ONE, world.startApp().repeatMode.value)
    }
}
