package com.korenskoy.yandexmusic.data.player

import android.app.Application
import android.os.Looper
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.awaitState
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.time.Duration

/** 1.0.3: a paused station spends no traffic, keeps its name on the car's screens and plays on at Play. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class PausedRadioTest {
    private val world = PlaybackWorld()

    private fun passes(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    @Test
    fun itsStreamIsClosedAfterAWhileAndOpenedAfreshAtPlay() = runBlocking {
        world.setOnline(true)
        val app = world.startApp()
        onMain { app.playRadioStation(world.stations.getBuiltinStations().first()) }
        val station = world.player.soundingTrackId.awaitState { it != null }

        onMain { app.pause() }
        app.isPlaying.awaitState { !it }
        passes(seconds = 5)
        assertTrue("a short pause keeps it", world.player.streamOpen.value)
        passes(seconds = 5)
        world.player.streamOpen.awaitState { !it }
        assertEquals(station, world.player.currentTrackId.value)

        onMain { app.play() }
        world.player.streamOpen.awaitState { it }
        assertEquals(station, world.player.soundingTrackId.value)
    }
}
