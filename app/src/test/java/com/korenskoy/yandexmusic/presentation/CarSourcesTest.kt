package com.korenskoy.yandexmusic.presentation

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.korenskoy.yandexmusic.data.download.DownloadQueueState
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.presentation.car.CarDownloads
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.ui.theme.YandexMusicTheme
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.0.5 (owner): four sources, what is downloaded shows in «Любимое», and the gear says an update waits. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w1280dp-h720dp-land")
class CarSourcesTest {
    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<String>()
    private val liked = listOf("here", "coming", "away").map { TrackDetailsDto(id = JsonPrimitive(it), title = it) }

    private fun open(
        source: PlaylistSource,
        downloads: CarDownloads? = null,
        updateWaits: Boolean = false
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            YandexMusicTheme {
                CarScreen(
                    currentTrack = liked[0], isPlaying = true, likedTrackIds = emptySet(),
                    onPlayPauseClick = {}, onNextClick = {}, onPrevClick = {}, onToggleLike = {}, onDislikeClick = {},
                    onPlayMyVibe = {}, onPlayFavorites = {}, onPlayHits = {}, onPlayRadio = {}, onExit = {},
                    isLandscape = true, source = source, fullList = liked, initialListOpen = downloads != null, downloads = downloads,
                    onOpenSettings = {}, updateWaits = updateWaits
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
    }

    private fun downloads(vararg onDevice: String, all: DownloadQueueState = DownloadQueueState.IDLE) =
        CarDownloads(onDevice.toSet(), setOf("coming"), all, onDownloadAll = { asked += "all" }, onStop = { asked += "stop" })

    @Test
    fun fourSourcesAndNoTileForWhatIsDownloaded() {
        open(PlaylistSource.VIBE)
        listOf("Моя волна", "Любимое", "Радио", "Хиты").forEach { compose.onNodeWithContentDescription(it).assertExists(it) }
        compose.onNodeWithText("Скачанные").assertDoesNotExist()
    }

    @Test
    fun whatPlaysWithoutAConnectionIsStillNamed() {
        open(PlaylistSource.DOWNLOADED)
        compose.onNodeWithText("СКАЧАННЫЕ").assertExists()
    }

    @Test
    fun theLikedListTellsWhatIsOnTheDeviceAndWhatIsComing() {
        open(PlaylistSource.LIBRARY, downloads("here"))
        compose.onAllNodesWithContentDescription("Скачан", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Скачивается", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Скачано 1 из 3").assertExists()
        assertEquals("nothing is downloaded by itself", emptyList<String>(), asked)

        compose.onNodeWithText("Скачать всё").performClick()
        assertEquals(listOf("all"), asked)
    }

    @Test
    fun aDownloadUnderWayCanBeStopped() {
        open(PlaylistSource.LIBRARY, downloads("here", all = DownloadQueueState.RUNNING))
        compose.onNodeWithText("Скачать всё").assertDoesNotExist()
        compose.onNodeWithText("Остановить").performClick()
        assertEquals(listOf("stop"), asked)
    }

    @Test
    fun withEverythingOnTheDeviceThereIsNothingToPress() {
        open(PlaylistSource.LIBRARY, downloads("here", "coming", "away"))
        compose.onNodeWithText("Всё «Любимое» уже на устройстве").assertExists()
        compose.onNodeWithText("Скачать всё").assertDoesNotExist()
    }

    @Test
    fun theGearSaysThatAnUpdateWaits() {
        open(PlaylistSource.VIBE, updateWaits = true)
        compose.onNodeWithContentDescription("Настройки. Доступно обновление").assertExists()
    }

    @Test
    fun theGearIsPlainWithoutOne() {
        open(PlaylistSource.VIBE)
        compose.onNodeWithContentDescription("Настройки").assertExists()
    }
}
