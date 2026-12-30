package com.korenskoy.yandexmusic.data.player

import android.app.Application
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.awaitState
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** 1.0.5 (owner): «Хиты» are the service's chart, not what a search for the word «чарт» finds. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class HitsTest {
    private val world = PlaybackWorld()

    /** The app's database outlives a test in the same class. */
    @Before
    fun noChartSeenYet() = runBlocking { world.cache.saveTopChart(emptyList()) }

    private fun titles(app: PlaybackController) = app.currentPlaylist.value.map { it.idString }

    @Test
    fun theChartPlaysFromItsFirstPlaceInItsOrder() = runBlocking {
        world.setOnline(true)
        world.chart = listOf("first", "second", "third").map(world::track)
        val app = world.startApp()

        onMain { app.playHits() }

        assertEquals("first", app.currentTrack.awaitState { it != null }?.idString)
        assertEquals(listOf("first", "second", "third"), titles(app))
        assertEquals(PlaylistSource.TRENDS, app.currentSource.value)
    }

    @Test
    fun theLastChartSeenPlaysWhenTheServerDoesNotAnswer() = runBlocking {
        world.setOnline(true)
        world.cache.saveTopChart(listOf("yesterday").map(world::track))
        val app = world.startApp()

        onMain { app.playHits() }

        assertEquals("yesterday", app.currentTrack.awaitState { it != null }?.idString)
    }

    @Test
    fun withNoChartAtAllItSaysSoAndTheMusicStays() = runBlocking {
        world.setOnline(true)
        val app = world.startApp()

        onMain { app.playHits() }

        app.isBuffering.awaitState { !it }
        assertEquals(null, app.currentTrack.value)
        assertEquals(PlaylistSource.NONE, app.currentSource.value)
    }
}
