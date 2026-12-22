package com.korenskoy.yandexmusic.data.player

import android.app.Application
import com.korenskoy.yandexmusic.data.cache.PlaybackSnapshot
import com.korenskoy.yandexmusic.data.download.OfflineCollection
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

    @Test
    fun anAlbumDownloadedButNotLikedPlaysToo() = runBlocking {
        savedWave("w1")
        world.collections.save(OfflineCollection(OfflineCollection.albumKey("7"), "Альбом", tracks = listOf(world.track("a1"))))
        world.putOnDevice("a1")

        val app = world.startApp()
        onMain { app.play() }

        world.player.soundingTrackId.awaitState { it == "a1" }
        assertEquals(PlaylistSource.DOWNLOADED, app.currentSource.value)
    }

    /** What must stay as it was: once the connection is back, "next" goes on with the wave it left. */
    @Test
    fun aWaveByATrackComesBackWithTheConnection() = runBlocking {
        val seed = world.track("s1")
        world.sessions.save(PlaybackSnapshot(world.userFolder, PlaylistSource.VIBE.name, listOf(seed), "s1", positionMs = 0L, waveSeed = seed))
        world.cache.saveLikedTracks(world.userFolder, listOf(world.track("d1")))
        world.putOnDevice("d1")
        world.waveOffers = listOf(world.track("w2"), world.track("w3"))
        val app = world.startApp()
        onMain { app.play() }
        world.player.soundingTrackId.awaitState { it == "d1" }

        world.setOnline(true)
        app.linkState.awaitState { it == LinkState.GOOD }
        app.wavePreview.awaitState { it.isNotEmpty() }
        onMain { app.playNext() }

        app.currentSource.awaitState { it == PlaylistSource.VIBE }
        assertEquals("s1", app.waveSeed.value?.idString)
    }
}
