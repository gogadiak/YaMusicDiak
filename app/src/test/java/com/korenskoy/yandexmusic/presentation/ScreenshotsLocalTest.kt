package com.korenskoy.yandexmusic.presentation

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.korenskoy.yandexmusic.data.download.OfflineCollection
import com.korenskoy.yandexmusic.data.dto.ArtistDto
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.local.LocalMusicRepository
import com.korenskoy.yandexmusic.data.local.LocalRules
import com.korenskoy.yandexmusic.data.local.LocalSource
import com.korenskoy.yandexmusic.data.local.LocalTrack
import com.korenskoy.yandexmusic.data.player.LinkState
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.presentation.car.LocalCarClock
import com.korenskoy.yandexmusic.presentation.hifi.ArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.HiFiBackdrop
import com.korenskoy.yandexmusic.presentation.hifi.LocalArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.LocalLinkState
import com.korenskoy.yandexmusic.presentation.player.FullScreenPlayer
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/** 1.14.1: the music already on the device — a folder in "Скачанные", its page, and the car's "Скачанные". */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = RobolectricDeviceQualifiers.Pixel7, application = Application::class)
class ScreenshotsLocalTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Moscow"))
    }

    private val tint = ArtworkTint(Color(0xFF3F6FC4), Color(0xFF1B2A6B))

    private fun show(content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            YandexMusicTheme {
                CompositionLocalProvider(LocalArtworkTint provides tint) {
                    Box(Modifier.fillMaxSize()) {
                        HiFiBackdrop(tint = tint)
                        content()
                    }
                }
            }
        }
        repeat(20) {
            compose.mainClock.advanceTimeBy(100)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private val options = RoborazziOptions(
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5),
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f)
    )

    @OptIn(ExperimentalRoborazziApi::class)
    private fun snapScreen(name: String) = captureScreenRoboImage("src/test/screenshots/$name.png", options)

    private fun track(id: String, title: String, artist: String) =
        TrackDetailsDto(id = JsonPrimitive(id), title = title, artists = listOf(ArtistDto(name = artist)), durationMs = 215_000)

    private val liked = listOf(
        track("1", "Хочешь?", "Земфира"),
        track("2", "Группа крови", "Кино"),
        track("3", "Небомореоблака", "Земфира"),
        track("4", "Восьмиклассница", "Кино"),
        track("5", "Кукла колдуна", "Король и Шут")
    )

    private fun local(id: Int, title: String, artist: String?, source: LocalSource, folder: String, added: Long, ms: Long = 228_000) = LocalTrack(
        id = "local_m$id", uri = "content://media/external/audio/media/$id", title = title, artist = artist, album = null,
        durationMs = ms, source = source, folder = folder, addedAt = added, format = "MP3", bitrateKbps = 320
    )

    private val device = listOf(
        local(1, "Ночной город", null, LocalSource.FLASH, "Дорожное/", 90, 252_000),
        local(2, "Track 05", "Сборник 2019", LocalSource.FLASH, "Сборник 2019/", 80, 227_000),
        local(3, "Звезда по имени Солнце", "Кино", LocalSource.PHONE, "Music/", 70, 225_000),
        local(4, "Lullaby", "Unknown artist", LocalSource.SD, "Music/Lullaby/", 60, 320_000),
        local(5, "Кукушка", "Кино", LocalSource.FLASH, "Рок/", 50, 395_000),
        local(6, "Выхода нет", "Сплин", LocalSource.FLASH, "Рок/", 40, 248_000),
        local(7, "Перемен", "Кино", LocalSource.FLASH, "Рок/", 30, 296_000),
        local(8, "Батарейка", "Жуки", LocalSource.PHONE, "Download/", 20, 216_000),
        local(9, "Город золотой", "Аквариум", LocalSource.FLASH, "Дорожное/", 10, 183_000)
    )

    @Test
    fun theFullPlayerWithAFileOfTheDevice() {
        val file = TrackDetailsDto(
            id = JsonPrimitive("local_m3"), title = "Звезда по имени Солнце", artists = listOf(ArtistDto(name = "Кино")),
            durationMs = 225_000, localUri = "content://media/external/audio/media/3"
        )
        show {
            CompositionLocalProvider(com.korenskoy.yandexmusic.utils.LocalStreamQuality provides "MP3 · 320 кбит/с · с устройства") {
                FullScreenPlayer(
                    track = file, isPlaying = true, isLiked = false, progress = { 61_000L }, queue = listOf(file),
                    onPlayPauseClick = {}, onToggleLike = {}, onNextClick = {}, onPrevClick = {}, onSeekTo = {},
                    onTrackSelect = {}, onRemoveFromQueue = {}, onCollapse = {}, onCloseAndClear = {}, onDislikeClick = {},
                    sourceLabel = "Музыка с устройства", onTrackWave = {}, offline = null
                )
            }
        }
        snapScreen("v1141_local_player")
    }

    // --- The car: "Скачанные" opens a choice ---

    private val playing = track("1", "Хочешь?", "Земфира")

    private companion object {
        const val FIXED_TIME = 1_792_567_800_000L
        const val FLAT = "w1920dp-h720dp-land-mdpi"
    }
}
