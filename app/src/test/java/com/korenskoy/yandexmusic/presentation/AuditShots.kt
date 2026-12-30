package com.korenskoy.yandexmusic.presentation

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.korenskoy.yandexmusic.data.dto.*
import com.korenskoy.yandexmusic.data.player.LinkState
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.data.updater.InstallState
import com.korenskoy.yandexmusic.data.updater.UpdateCheckResult
import com.korenskoy.yandexmusic.presentation.account.NoPlusScreen
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.presentation.car.CarSearch
import com.korenskoy.yandexmusic.presentation.car.LocalCarClock
import com.korenskoy.yandexmusic.presentation.catalog.*
import com.korenskoy.yandexmusic.presentation.hifi.*
import com.korenskoy.yandexmusic.presentation.main.components.*
import com.korenskoy.yandexmusic.presentation.update.UpdateDialog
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

/** Renders of what lies over the car screen, for the audit (branch mockup-shots only). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class AuditShots(private val name: String, private val landscape: Boolean, private val dark: Boolean, private val state: String) {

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

    private fun track(id: String, title: String, artist: String = "Кино") = TrackDetailsDto(
        id = JsonPrimitive(id), title = title, artists = listOf(ArtistDto(id = JsonPrimitive(7), name = artist)), durationMs = 215_000,
        albums = listOf(TrackAlbumDto(id = JsonPrimitive(2), title = "Группа крови"))
    )

    private val tracks = listOf(
        track("1", "Группа крови"), track("2", "Звезда по имени Солнце"), track("3", "Восьмиклассница"), track("4", "Город", "Танцы Минус"),
        track("5", "Вечно молодой", "Смысловые галлюцинации"), track("6", "Нас не догонят", "t.A.T.u."), track("7", "Знаешь ли ты", "МакSим")
    )
    private val album = AlbumDto(
        id = JsonPrimitive(2), title = "Группа крови", year = 1988, trackCount = 7, artists = listOf(ArtistDto(id = JsonPrimitive(7), name = "Кино")), volumes = listOf(tracks)
    )
    private val ui = SettingsUiState(
        accountName = "George", hasPlus = true, crashReports = 0, crossfadeSeconds = 3, reserveMb = 100,
        reserveUsedBytes = 64L * 1024 * 1024, autoDownload = true, cacheSizeBytes = 1_288_000_000L, equalizerAvailable = true
    )
    private val notes = "• Лайк скачивает трек в память машины, снятие лайка удаляет его из «Скачанных»\n• Приложение теперь называется DiakMusic\n• Проверка обновлений видна прямо в настройках"

    @Composable
    private fun Car(playing: Boolean = true) = CarScreen(
        currentTrack = if (playing) tracks[3] else null, isPlaying = playing, likedTrackIds = tracks.map { it.idString }.toSet(),
        onPlayPauseClick = {}, onNextClick = {}, onPrevClick = {}, onToggleLike = {}, onDislikeClick = {},
        onPlayMyVibe = {}, onPlayFavorites = {}, onPlayHits = {}, onPlayRadio = {}, onExit = {},
        isLandscape = landscape, progress = { 82_000L }, durationMs = 215_000,
        upcoming = if (playing) tracks.drop(4) else emptyList(), fullList = if (playing) tracks else emptyList(),
        source = if (playing) PlaylistSource.DOWNLOADED else PlaylistSource.VIBE, onOpenSettings = {}, onShareClick = {},
        search = CarSearch(
            query = "", searching = false, tracks = emptyList(), artists = emptyList(), albums = emptyList(), likedTrackIds = emptySet(),
            onQuery = {}, onPlayTrack = { _, _ -> }, onPlayArtist = {}, onPlayAlbum = {}, onToggleLike = {}
        )
    )

    @Composable
    private fun Settings(page: SettingsPage?) = SettingsSheet(state = ui, actions = SettingsActions(), onDismiss = {}, initialPage = page)

    @Composable
    private fun Update(progress: Float, permission: Boolean = true, failed: InstallState? = null) = UpdateDialog(
        updateInfo = UpdateCheckResult.UpdateAvailable("1.0.4", "DiakMusic 1.0.4", notes, "", 8_021_564),
        downloadProgress = progress, hasInstallPermission = permission, installState = failed,
        onStartDownload = {}, onInstall = {}, onDismiss = {}, onSkip = {}
    )

    @Composable
    private fun Content() {
        val catalog = CatalogActions({}, {}, { _, _ -> }, { _, _ -> }, { _, _, _ -> }, {})
        when (state) {
            "empty" -> Car(playing = false)
            "root" -> { Car(); Settings(null) }
            "account" -> { Car(); Settings(SettingsPage.ACCOUNT) }
            "playback" -> { Car(); Settings(SettingsPage.PLAYBACK) }
            "interface" -> { Car(); Settings(SettingsPage.INTERFACE) }
            "about" -> { Car(); Settings(SettingsPage.ABOUT) }
            "equalizer" -> { Car(); Settings(SettingsPage.EQUALIZER) }
            "update" -> { Car(); Update(-1f) }
            "update_loading" -> { Car(); Update(0.42f) }
            "update_permission" -> { Car(); Update(2f, permission = false) }
            "update_failed" -> { Car(); Update(2f, failed = InstallState.NoAnswer) }
            "menu" -> {
                Car()
                TrackContextMenu(
                    track = tracks[3], isLiked = true, onDismiss = {},
                    onPlayNext = {}, onToggleLike = {}, onOpenArtist = {}, onOpenAlbum = {},
                    onTrackWave = {}, onShare = {}
                )
            }
            "album" -> AppScale(windowDensity()) { CatalogPageScreen(
                CatalogPageState(CatalogPage.Album("2", "Группа крови"), album = album, isLoading = false), "1", true, setOf("1"), 24.dp, catalog, downloadedTrackIds = setOf("1", "3")
            ) }
            "artist" -> AppScale(windowDensity()) { CatalogPageScreen(
                CatalogPageState(
                    CatalogPage.Artist("7", "Кино"), artist = ArtistBriefDto(ArtistDto(id = JsonPrimitive(7), name = "Кино"), tracks, listOf(album, album.copy(id = JsonPrimitive(3), title = "Звезда по имени Солнце"))), isLoading = false
                ), "1", true, setOf("1"), 24.dp, catalog
            ) }
            "noplus" -> NoPlusScreen("George", false, {}, {})
            "signin" -> com.korenskoy.yandexmusic.presentation.auth.PhoneSignInScreen(
                com.korenskoy.yandexmusic.presentation.auth.PhoneSignInState.Waiting(
                    com.korenskoy.yandexmusic.data.auth.DeviceSignIn.Code("d", "LH2EL4HK", "https://ya.ru/device", 5, 300), android.os.SystemClock.elapsedRealtime() + 290_000L
                ), onNewCode = {}, onYandexPage = {}
            )
        }
    }

    @Test
    fun shot() {
        if (System.getenv("LEOPARD_SHOTS") != "1") return
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Almaty"))
        val tint = ArtworkTint(Color(0xFF3F6FC4), Color(0xFF1B2A6B))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            YandexMusicTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalArtworkTint provides tint, LocalCarClock provides { 1_792_567_800_000L }, LocalLinkState provides LinkState.GOOD) {
                    Box(Modifier.fillMaxSize()) {
                        HiFiBackdrop(tint = tint)
                        Content()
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
        private val STATES = listOf(
            "empty", "root", "account", "playback", "interface", "about", "equalizer", "update", "update_loading", "update_permission", "update_failed",
            "menu", "album", "artist", "noplus", "signin"
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = buildList {
            for (land in listOf(true, false)) for (s in STATES) add(arrayOf("${if (land) "land" else "port"}_dark_$s", land, true, s))
            for (s in listOf("playback", "about", "update", "album")) add(arrayOf("land_light_$s", true, false, s))
        }
    }
}
