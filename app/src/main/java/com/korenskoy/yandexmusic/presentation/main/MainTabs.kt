package com.korenskoy.yandexmusic.presentation.main

import com.korenskoy.yandexmusic.presentation.car.CarSearch

import androidx.activity.compose.LocalActivity
import com.korenskoy.yandexmusic.presentation.car.CarPlaylists
import com.korenskoy.yandexmusic.presentation.car.CarRadio
import com.korenskoy.yandexmusic.data.player.VoicePhrase
import androidx.compose.runtime.LaunchedEffect
import com.korenskoy.yandexmusic.presentation.main.components.SettingsSheet
import com.korenskoy.yandexmusic.presentation.main.components.SettingsUiState
import com.korenskoy.yandexmusic.presentation.main.components.WaveTuneSheet
import com.korenskoy.yandexmusic.data.download.OfflineState
import com.korenskoy.yandexmusic.data.download.OfflineCollection
import com.korenskoy.yandexmusic.presentation.car.CAR_QUEUE_LIMIT
import com.korenskoy.yandexmusic.data.player.PlaybackQueue
import com.korenskoy.yandexmusic.presentation.main.components.SettingsActions
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.presentation.account.AccountViewModel
import com.korenskoy.yandexmusic.presentation.car.CarScreen
import com.korenskoy.yandexmusic.presentation.catalog.CatalogViewModel
import com.korenskoy.yandexmusic.presentation.crash.CrashLogViewModel
import com.korenskoy.yandexmusic.presentation.radio.RadioViewModel
import com.korenskoy.yandexmusic.presentation.update.UpdateViewModel

/**
 * What every tab needs to know about playback. Each tab collects the rest of its state itself, so a
 * change on one tab (search results, a download's progress) recomposes only that tab, not the app.
 */
@Immutable
data class NowPlaying(
    val track: TrackDetailsDto?,
    val isPlaying: Boolean,
    val isBuffering: Boolean,
    val source: PlaylistSource,
    val likedTrackIds: Set<String>
) {
    val trackId: String? get() = track?.idString
    val hasTrack: Boolean get() = track != null
    /** The wave is what plays (or is paused) right now. */
    val waveActive: Boolean get() = source == PlaylistSource.VIBE && track != null
}

/** The tracks after the current one (at most [limit]), without those [passOver] rejects. Pure; unit-tested. */
fun upcomingOf(queue: List<TrackDetailsDto>, currentId: String?, limit: Int = 10, passOver: (TrackDetailsDto) -> Boolean = { false }): List<TrackDetailsDto> {
    val index = queue.indexOfFirst { it.idString == currentId }
    return if (index < 0) emptyList() else queue.drop(index + 1).filterNot(passOver).take(limit)
}

/**
 * The room the wave page leaves at the bottom. Standing, the playing wave without the mini-player needs only the
 * tab bar's; with the mini-player (the setting) it needs the room every page leaves for both. Pure; unit-tested.
 */
fun waveContentBottom(waveActive: Boolean, isLandscape: Boolean, miniShown: Boolean, contentBottom: Dp): Dp =
    if (waveActive && !isLandscape && !miniShown) WAVE_ALONE_BOTTOM else contentBottom

private val WAVE_ALONE_BOTTOM = 100.dp

@Composable
internal fun CarTab(
    viewModel: MainViewModel,
    radioVm: RadioViewModel,
    searchVm: SearchViewModel,
    catalogVm: CatalogViewModel,
    now: NowPlaying,
    progress: () -> Long,
    isLandscape: Boolean,
    onExit: () -> Unit,
    accountVm: AccountViewModel,
    updateVm: UpdateViewModel,
    crashVm: CrashLogViewModel,
    onOpenCrashLog: () -> Unit,
    onAddAccount: () -> Unit,
    playlistsVm: PlaylistsViewModel,
    searchVm: SearchViewModel,
    catalogVm: CatalogViewModel,
    onShare: ((TrackDetailsDto) -> Unit)? = null,
    settingsVm: SettingsViewModel = hiltViewModel()
) {
    // The settings; closing them returns here, the music goes on
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val (settings, settingsActions) = settingsHost(viewModel, accountVm, updateVm, crashVm, onOpenCrashLog, onAddAccount, settingsVm)
    if (showSettings) {
        SettingsSheet(
            state = settings,
            actions = settingsActions,
            onDismiss = { showSettings = false }
        )
    }
    val queue by viewModel.currentPlaylist.collectAsStateWithLifecycle()
    val steeringWheelOnLeft by viewModel.steeringWheelOnLeft.collectAsStateWithLifecycle()
    val showClock by viewModel.carClock.collectAsStateWithLifecycle()
    val underCover by viewModel.carUnderCover.collectAsStateWithLifecycle()
    val carLayout by viewModel.carLayout.collectAsStateWithLifecycle()
    val waveTuning by viewModel.waveTuning.collectAsStateWithLifecycle()
    val waveSeed by viewModel.waveSeed.collectAsStateWithLifecycle()
    val skipExplicit by viewModel.skipExplicit.collectAsStateWithLifecycle()
    val skipAi by viewModel.skipAi.collectAsStateWithLifecycle()
    val aiMarks by viewModel.aiMarks.collectAsStateWithLifecycle()
    val shuffled by viewModel.shuffled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val stations by radioVm.stations.collectAsStateWithLifecycle()
    val favouriteStations by radioVm.favoriteStationIds.collectAsStateWithLifecycle()
    val onAir = now.track?.takeIf { it.isRadio }?.idString?.removePrefix("radio_")
    val radio = remember(stations, favouriteStations, onAir) {
        CarRadio(stations, favouriteStations, onAir, onPlay = radioVm::play, onToggleFavourite = radioVm::toggleFavorite)
    }
    // «В плейлист»: the user's own playlists, a tap adds the track on screen
    val ownPlaylists by playlistsVm.playlists.collectAsStateWithLifecycle()
    val quickAdd by playlistsVm.quickAdd.collectAsStateWithLifecycle()
    val carPlaylists = remember(ownPlaylists, quickAdd) {
        CarPlaylists(ownPlaylists, quickAdd, onOpen = playlistsVm::quickAddOpened, onAdd = playlistsVm::quickAdd, onCreate = playlistsVm::quickCreate)
    }
    // «Поиск»: as you type; a track plays with the others found after it, an artist his popular tracks, an album whole
    val query by searchVm.query.collectAsStateWithLifecycle()
    val searching by searchVm.isSearching.collectAsStateWithLifecycle()
    val found by searchVm.found.collectAsStateWithLifecycle()
    val foundTracks by searchVm.results.collectAsStateWithLifecycle()
    val carSearch = remember(query, searching, found, foundTracks, now.likedTrackIds) {
        CarSearch(
            query = query,
            searching = searching,
            tracks = foundTracks,
            artists = found.artists,
            albums = found.albums,
            likedTrackIds = now.likedTrackIds,
            onQuery = searchVm::onQueryChange,
            onSubmit = searchVm::rememberQuery,
            onPlayTrack = { track, list ->
                searchVm.rememberQuery()
                viewModel.playTrack(track.idString, list, PlaylistSource.SEARCH)
            },
            onPlayArtist = { artist ->
                searchVm.rememberQuery()
                artist.idString?.let(catalogVm::playArtist)
            },
            onPlayAlbum = { album ->
                searchVm.rememberQuery()
                album.idString?.let(catalogVm::playAlbum)
            },
            onToggleLike = { viewModel.toggleLike(it) }
        )
    }
    val sessionRestored by viewModel.isSessionRestored.collectAsStateWithLifecycle()
    val track = now.track
    // What will really play next, by the player's own rule (explicit passed over, a playlist goes on from its start)
    val upcoming = remember(queue, now.trackId, now.source, skipExplicit, skipAi, aiMarks, track?.isRadio) {
        if (track == null || track.isRadio) emptyList()
        else PlaybackQueue.upcoming(queue, queue.indexOfFirst { it.idString == now.trackId }, now.source, CAR_QUEUE_LIMIT) {
            (skipExplicit && it.isExplicit) || (skipAi && it.idString in aiMarks)
        }
    }
    CarScreen(
        currentTrack = track,
        isPlaying = now.isPlaying,
        likedTrackIds = now.likedTrackIds,
        onPlayPauseClick = { viewModel.togglePlayPause() },
        onNextClick = { viewModel.playNext() },
        onPrevClick = { viewModel.playPrev() },
        onToggleLike = { viewModel.toggleLike(it) },
        onDislikeClick = { viewModel.dislikeTrack(it) },
        onPlayMyVibe = { viewModel.playMyVibe() },
        onPlayFavorites = { viewModel.playAllLikedTracks() },
        onPlayHits = { viewModel.playHits(shuffle = true) },
        onPlayDownloaded = { viewModel.playDownloaded() },
        onPlayRadio = { radioVm.playFirst() },
        onExit = onExit,
        isLandscape = isLandscape,
        steeringWheelOnLeft = steeringWheelOnLeft,
        progress = progress,
        durationMs = track?.durationMs ?: 0L,
        onSeek = { viewModel.seekTo(it) },
        upcoming = upcoming,
        // The wave with nothing fetched yet ahead: placeholders keep the row's place
        upcomingLoading = now.source == PlaylistSource.VIBE && track != null && !track.isRadio && upcoming.isEmpty(),
        onUpcomingClick = { viewModel.playTrack(it.idString, queue, source = null, byUser = false) },
        // «Список»: the whole queue as it plays (the car hides it for the wave and a station)
        fullList = if (track == null || track.isRadio) emptyList() else queue,
        source = now.source,
        isBuffering = now.isBuffering,
        showClock = showClock,
        underCover = underCover,
        layout = carLayout,
        playlists = carPlaylists,
        waveTuning = waveTuning,
        trackWaveSeed = waveSeed,
        onWaveTuningChange = viewModel::setWaveTuning,
        onTrackWave = viewModel::startTrackWave,
        onBackToMyWave = viewModel::returnToMyWave,
        shuffled = shuffled,
        onToggleShuffle = viewModel::toggleShuffle,
        repeatMode = repeatMode,
        onCycleRepeat = viewModel::cycleRepeatMode,
        radio = radio,
        // A station's heart is its place among the favourites, not a like
        isLiked = if (onAir != null) onAir in favouriteStations else now.trackId?.let { it in now.likedTrackIds } == true,
        onOpenSettings = { showSettings = true },
        search = carSearch,
        onShareClick = onShare,
        sessionRestored = sessionRestored
    )
}

/**
 * What the settings show and do, the same wherever they open: on "Моя музыка" behind the gear in the header,
 * and in the car behind the gear next to "back".
 */
@Composable
internal fun settingsHost(
    viewModel: MainViewModel,
    accountVm: AccountViewModel,
    updateVm: UpdateViewModel,
    crashVm: CrashLogViewModel,
    onOpenCrashLog: () -> Unit,
    onAddAccount: () -> Unit,
    settingsVm: SettingsViewModel
): Pair<SettingsUiState, SettingsActions> {
    val settingsState by settingsVm.state.collectAsStateWithLifecycle()
    val activeAccount by accountVm.activeAccount.collectAsStateWithLifecycle()
    val accountName by accountVm.accountName.collectAsStateWithLifecycle()
    val accountAvatarUrl by accountVm.accountAvatarUrl.collectAsStateWithLifecycle()
    val defaultAccountName by accountVm.defaultAccountName.collectAsStateWithLifecycle()
    val updateStatusMessage by updateVm.statusMessage.collectAsStateWithLifecycle()
    val crashReports by crashVm.reports.collectAsStateWithLifecycle()
    val settings = settingsState.copy(
        accountName = accountName,
        avatarUrl = accountAvatarUrl,
        hasPlus = activeAccount?.hasPlus == true,
        defaultAccountName = defaultAccountName,
        updateStatus = updateStatusMessage,
        crashReports = crashReports.size
    )
    val activity = LocalActivity.current
    val settingsActions = remember(settingsVm, accountVm, updateVm, viewModel, activity) {
        SettingsActions(
            onAccountManagement = { },
            onAddAccount = onAddAccount,
            onLogout = { accountVm.logoutCurrentAccount() },
            onCheckForUpdates = { updateVm.checkForUpdates(silent = false) },
            onOpenCrashLog = onOpenCrashLog,
            onCompatibleSoundChange = settingsVm::setCompatibleSound,
            onCrossfadeChange = settingsVm::setCrossfade,
            onNormalizeVolumeChange = settingsVm::setNormalizeVolume,
            onOpenEqualizer = { settingsVm.openEqualizer(activity) },
            equalizer = settingsVm.equalizerActions.copy(onOpenSystem = { settingsVm.openEqualizer(activity) }),
            onRefreshEqualizer = settingsVm::refreshEqualizer,
            onSmoothPlaybackChange = settingsVm::setSmoothPlayback,
            onShareJournal = settingsVm::shareJournal,
            onClearJournal = settingsVm::clearJournal,
            onStartMusicChange = settingsVm::setStartMusic,
            onBluetoothAutoplayChange = settingsVm::setBluetoothAutoplay,
            onAutoStartChange = settingsVm::setAutoStart,
            onSkipExplicitChange = settingsVm::setSkipExplicit,
            onSkipAiChange = settingsVm::setSkipAi,
            onReserveChange = settingsVm::setReserveMb,
            onClearReserve = settingsVm::clearReserve,
            onReservePlaceChange = settingsVm::setReserveOnDrive,
            onAutoDownloadChange = settingsVm::setAutoDownload,
            onDownloadAll = { viewModel.downloadAllLikedTracks() },
            onUpgradeDownloads = settingsVm::upgradeDownloads,
            onDownloadsOnCardChange = settingsVm::setDownloadsOnCard,
            onClearDownloads = { viewModel.clearMusicCache() },
            onStartPageChange = settingsVm::setStartPage,
            onExpandPlayerChange = settingsVm::setExpandPlayer,
            onSwipeToCloseChange = settingsVm::setSwipeToClose,
            onSteeringWheelChange = settingsVm::setSteeringWheelOnLeft,
            onCarClockChange = settingsVm::setCarClock,
            onCarUnderCoverChange = settingsVm::setCarUnderCover,
            onMiniOnWaveChange = settingsVm::setMiniOnWave,
            onCarLayoutChange = settingsVm::setCarLayout,
            onStoragePlaceChange = settingsVm::setStoragePlace,
            onUsbFolderChosen = settingsVm::useUsbFolder,
            onDriveChosen = settingsVm::useDrive,
            onCheckPath = settingsVm::checkStoragePath,
            onUiScaleAutoChange = settingsVm::setUiScaleAuto,
            onUiScaleManualChange = settingsVm::setUiScaleManual,
            onAnimationModeChange = settingsVm::setAnimationMode,
            onAutoCheckUpdatesChange = settingsVm::setAutoCheckUpdates,
            onThemeModeChange = settingsVm::setThemeMode,
            onThemeScheduleTypeChange = settingsVm::setThemeScheduleType,
            onThemeLightMinutesChange = settingsVm::setThemeLightMinutes,
            onThemeDarkMinutesChange = settingsVm::setThemeDarkMinutes,
            onFullscreenModeChange = settingsVm::setFullscreenMode,
            onPauseOnHeadUnitSleepChange = settingsVm::setPauseOnHeadUnitSleep,
            onCensorBypassChange = settingsVm::setCensorBypassEnabled,
            onRefreshCensorBypass = settingsVm::refreshCensorBypass,
            onSafeInsetsChange = settingsVm::setSafeInsets,
            onClearStorageError = settingsVm::clearStorageError
        )
    }
    return settings to settingsActions
}
