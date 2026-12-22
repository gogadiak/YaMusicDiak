package com.korenskoy.yandexmusic.data.player

import android.app.Application
import com.korenskoy.yandexmusic.data.cache.PlaybackSnapshot
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.awaitState
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import com.korenskoy.yandexmusic.presentation.car.CarSource
import com.korenskoy.yandexmusic.presentation.car.carSourceOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** YaMusikDiak 1.0.3: BYD Friend presses Play in the garage — no connection yet, and the app has no window. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class WithoutAConnectionTest {
    private val world = PlaybackWorld()

    private suspend fun savedWave(vararg ids: String) = world.sessions.save(
        PlaybackSnapshot(world.userFolder, PlaylistSource.VIBE.name, ids.map(world::track), ids.first(), positionMs = 0L)
    )

    @Test
    fun theDownloadedPlaysAndIsCalledDownloaded() = runBlocking {
        savedWave("w1", "w2")
        world.cache.saveLikedTracks(world.userFolder, listOf(world.track("d1")))
        world.putOnDevice("d1")

        val app = world.startApp()
        onMain { app.play() }

        world.player.soundingTrackId.awaitState { it == "d1" }
        assertEquals(CarSource.DOWNLOADED, carSourceOf(app.currentSource.value, isRadio = false))
    }
}
