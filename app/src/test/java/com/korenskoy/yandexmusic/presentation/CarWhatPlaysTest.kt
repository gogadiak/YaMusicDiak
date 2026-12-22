package com.korenskoy.yandexmusic.presentation

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.ui.theme.YandexMusicTheme
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.0.3: the car screen tells what plays, and a double tap pauses that. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w1280dp-h720dp-land")
class CarWhatPlaysTest {
    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<String>()
    private var track by mutableStateOf<TrackDetailsDto?>(null)
    private val song = TrackDetailsDto(id = JsonPrimitive("1"), title = "Трек")

    private fun open(source: PlaylistSource = PlaylistSource.NONE) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            YandexMusicTheme {
                CarScreen(
                    currentTrack = track, isPlaying = track != null, likedTrackIds = emptySet(),
                    onPlayPauseClick = { asked += "pause" }, onNextClick = {}, onPrevClick = {}, onToggleLike = {}, onDislikeClick = {},
                    onPlayMyVibe = { asked += "wave" }, onPlayFavorites = {}, onPlayHits = {}, onPlayDownloaded = {}, onPlayRadio = {}, onExit = {},
                    isLandscape = true, source = source
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
    }

    @Test
    fun aDoubleTapPausesTheTrackThatCameAfterTheScreenOpened() {
        open()
        track = song
        compose.mainClock.advanceTimeBy(500)
        // Opened with nothing to play, the screen has asked for the wave by itself: not the tap's doing
        asked.clear()

        // The edge above the header: no button of its own there
        compose.onRoot().performTouchInput { doubleClick(Offset(centerX, 3f)) }
        compose.mainClock.advanceTimeBy(500)

        assertEquals(listOf("pause"), asked)
    }

    @Test
    fun aTrackFromTheSearchSaysSo() {
        track = song
        open(PlaylistSource.SEARCH)
        compose.onNodeWithText("ПОИСК").assertExists()
    }
}
