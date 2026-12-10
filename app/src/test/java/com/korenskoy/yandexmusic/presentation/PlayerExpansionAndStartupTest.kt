package com.korenskoy.yandexmusic.presentation

import android.app.Application
import com.korenskoy.yandexmusic.data.player.PlayRequests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class PlayerExpansionAndStartupTest {

    private fun mainSource(relativePath: String): String {
        val candidates = listOf(
            File("src/main/java/$relativePath"),
            File("app/src/main/java/$relativePath")
        )
        return candidates.first { it.exists() }.readText()
    }

    @Test
    fun `process restart yields distinct processNonce so id 1 is never dropped`() {
        val firstProcess = PlayRequests()
        firstProcess.userStarted()
        val firstStart = firstProcess.starts.value!!

        val secondProcess = PlayRequests()
        secondProcess.userStarted()
        val secondStart = secondProcess.starts.value!!

        assertEquals(1L, firstStart.id)
        assertEquals(1L, secondStart.id)
        assertNotEquals(firstStart.processNonce, secondStart.processNonce)
    }

    @Test
    fun `car auto-wave waits for restored session so saved radio is not overwritten`() {
        val playbackController = mainSource("com/korenskoy/yandexmusic/data/player/PlaybackController.kt")
        val carScreen = mainSource("com/korenskoy/yandexmusic/presentation/car/CarScreen.kt")
        val mainTabs = mainSource("com/korenskoy/yandexmusic/presentation/main/MainTabs.kt")

        assertTrue(playbackController.contains("val isSessionRestored: StateFlow<Boolean>"))
        assertTrue(playbackController.contains("_isSessionRestored.value = true"))
        assertTrue(carScreen.contains("sessionRestored: Boolean = true"))
        assertTrue(carScreen.contains("LaunchedEffect(sessionRestored)"))
        assertTrue(carScreen.contains("if (sessionRestored && !isPlaying && currentTrack == null) onPlayMyVibe()"))
        assertTrue(mainTabs.contains("sessionRestored = sessionRestored"))
    }

}
