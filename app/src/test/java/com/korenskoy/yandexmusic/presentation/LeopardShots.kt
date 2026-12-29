package com.korenskoy.yandexmusic.presentation

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.korenskoy.yandexmusic.data.dto.AlbumDto
import com.korenskoy.yandexmusic.data.dto.ArtistDto
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.player.LinkState
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.presentation.car.CarSearch
import com.korenskoy.yandexmusic.presentation.car.LocalCarClock
import com.korenskoy.yandexmusic.presentation.hifi.ArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.HiFiBackdrop
import com.korenskoy.yandexmusic.presentation.hifi.LocalArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.LocalLinkState
import com.korenskoy.yandexmusic.ui.theme.YandexMusicTheme
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/**
 * Mockup reference only (branch mockup-shots): «В авто» on the Leopard 5's 15.6″ 2560×1440 at 320 dpi, lying and
 * standing, dark and light, main screen and panels. Writes build/leopard/<name>.png; runs with LEOPARD_SHOTS=1.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class LeopardShots(private val name: String, private val landscape: Boolean, private val dark: Boolean, private val state: String) {

    @get:Rule(order = 0)
    val size = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                RuntimeEnvironment.setQualifiers(if (landscape) "w1280dp-h720dp-land-xhdpi" else "w720dp-h1280dp-port-xhdpi")
                base.evaluate()
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private fun track(id: String, title: String, artist: String, ms: Long = 215_000) =
        TrackDetailsDto(id = JsonPrimitive(id), title = title, artists = listOf(ArtistDto(name = artist)), durationMs = ms)

    private val tracks = listOf(
        track("1", "Группа крови", "Кино", 286_000),
        track("2", "Звезда по имени Солнце", "Кино"),
        track("3", "Восьмиклассница", "Кино"),
        track("4", "Город", "Танцы Минус"),
        track("5", "Вечно молодой", "Смысловые галлюцинации"),
        track("6", "Нас не догонят", "t.A.T.u."),
        track("7", "Знаешь ли ты", "МакSим"),
        track("8", "Районы-кварталы", "Звери"),
        track("9", "Я свободен", "Кипелов"),
        track("10", "Последний герой", "Кино"),
        track("11", "Улетай", "Тараканы!"),
        track("12", "Спокойная ночь", "Кино")
    )

    @Test
    fun shot() {
        if (System.getenv("LEOPARD_SHOTS") != "1") return
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Almaty"))
        val tint = ArtworkTint(Color(0xFF3F6FC4), Color(0xFF1B2A6B))
        val current = tracks[3]
        val search = CarSearch(
            query = if (state == "search") "Кино" else "", searching = false,
            tracks = if (state == "search") tracks.filter { it.artists?.firstOrNull()?.name == "Кино" } else emptyList(),
            artists = if (state == "search") listOf(ArtistDto(name = "Кино")) else emptyList(),
            albums = if (state == "search") listOf(AlbumDto(id = JsonPrimitive(1), title = "Группа крови")) else emptyList(),
            likedTrackIds = tracks.map { it.idString }.toSet(),
            onQuery = {}, onSubmit = {}, onPlayTrack = { _, _ -> }, onPlayArtist = {}, onPlayAlbum = {}, onToggleLike = {}
        )
        compose.mainClock.autoAdvance = false
        compose.setContent {
            YandexMusicTheme(darkTheme = dark) {
                CompositionLocalProvider(
                    LocalArtworkTint provides tint, LocalCarClock provides { 1_792_567_800_000L }, LocalLinkState provides LinkState.GOOD
                ) {
                    Box(Modifier.fillMaxSize()) {
                        HiFiBackdrop(tint = tint)
                        val wave = state == "wave" || state == "tune"
                        CarScreen(
                            currentTrack = current, isPlaying = true, likedTrackIds = tracks.map { it.idString }.toSet(),
                            onPlayPauseClick = {}, onNextClick = {}, onPrevClick = {}, onToggleLike = {}, onDislikeClick = {},
                            onPlayMyVibe = {}, onPlayFavorites = {}, onPlayHits = {}, onPlayDownloaded = {}, onPlayRadio = {}, onExit = {},
                            isLandscape = landscape, progress = { 82_000L }, durationMs = 215_000,
                            upcoming = tracks.drop(4).take(8), fullList = if (wave) emptyList() else tracks,
                            source = if (wave) PlaylistSource.VIBE else PlaylistSource.LIBRARY,
                            initialQueueOpen = state == "queue", initialListOpen = state == "list", initialTuneOpen = state == "tune",
                            initialSearchOpen = state == "search" || state == "search_empty",
                            onOpenSettings = {}, search = search,
                            playlists = com.korenskoy.yandexmusic.presentation.car.CarPlaylists(
                                playlists = listOf(com.korenskoy.yandexmusic.data.dto.UserPlaylistDto(kind = JsonPrimitive(1003), title = "В дорогу", trackCount = 7, revision = 7)),
                                state = com.korenskoy.yandexmusic.presentation.main.QuickAdd(), onOpen = {}, onAdd = { _, _ -> }, onCreate = { _, _ -> }
                            ),
                            initialPlaylistsOpen = state == "playlists",
                            onShareClick = {}
                        )
                    }
                }
            }
        }
        repeat(25) {
            compose.mainClock.advanceTimeBy(100)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
        com.github.takahirom.roborazzi.captureScreenRoboImage(
            "build/leopard/$name.png",
            com.github.takahirom.roborazzi.RoborazziOptions(taskType = com.github.takahirom.roborazzi.RoborazziTaskType.Record)
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = buildList {
            for (land in listOf(true, false)) for (dark in listOf(true, false)) {
                val states = if (dark) listOf("main", "queue", "list", "wave") else listOf("main", "list")
                for (s in states) add(arrayOf("${if (land) "land" else "port"}_${if (dark) "dark" else "light"}_$s", land, dark, s))
            }
        }
    }
}
