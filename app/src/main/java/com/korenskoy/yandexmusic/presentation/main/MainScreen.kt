package com.korenskoy.yandexmusic.presentation.main

import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.safeDrawing
import com.korenskoy.yandexmusic.presentation.hifi.LocalLyrics
import kotlinx.coroutines.flow.map
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.korenskoy.yandexmusic.data.download.OfflineState
import com.korenskoy.yandexmusic.presentation.catalog.CatalogPage
import com.korenskoy.yandexmusic.presentation.hifi.HiFiSnackbar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import kotlinx.coroutines.launch
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import com.korenskoy.yandexmusic.domain.model.AnimationMode
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.korenskoy.yandexmusic.presentation.hifi.LocalLinkState
import com.korenskoy.yandexmusic.utils.CoverSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.korenskoy.yandexmusic.presentation.hifi.LocalAiMarks
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.account.AccountViewModel
import com.korenskoy.yandexmusic.presentation.catalog.CatalogActions
import com.korenskoy.yandexmusic.presentation.catalog.CatalogPageScreen
import com.korenskoy.yandexmusic.presentation.catalog.CatalogViewModel
import com.korenskoy.yandexmusic.presentation.crash.CrashLogViewModel
import com.korenskoy.yandexmusic.presentation.hifi.AppScale
import com.korenskoy.yandexmusic.presentation.hifi.ArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.HiFiBackdrop
import com.korenskoy.yandexmusic.presentation.hifi.HiFiMotion
import com.korenskoy.yandexmusic.presentation.hifi.LocalArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.LocalHiFiLite
import com.korenskoy.yandexmusic.presentation.hifi.TintMath
import com.korenskoy.yandexmusic.presentation.hifi.rememberArtworkTint
import com.korenskoy.yandexmusic.presentation.hifi.rememberHiFiLite
import com.korenskoy.yandexmusic.presentation.hifi.windowDensity
import com.korenskoy.yandexmusic.presentation.main.components.LocalTrackMenu
import com.korenskoy.yandexmusic.presentation.main.components.TrackMenuLauncher
import com.korenskoy.yandexmusic.presentation.radio.RadioViewModel
import com.korenskoy.yandexmusic.presentation.update.UpdateViewModel
import com.korenskoy.yandexmusic.utils.LocalStreamQuality
import com.korenskoy.yandexmusic.utils.toCoverUrl
import kotlinx.coroutines.flow.merge

/**
 * DiakMusic: the app's one screen — «В авто» — with what lies over it: an artist's or album's page opened from a
 * track, the messages, and the dialogs. Only what all of them share is collected here (the playing track, play
 * state, likes).
 */
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToAuth: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") openPlayerSignal: Int = 0,
    /** This opening of the app (MainActivity): the music on launch is started once for it. */
    launch: Long = 0L,
    accountVm: AccountViewModel = hiltViewModel(),
    searchVm: SearchViewModel = hiltViewModel(),
    playlistsVm: PlaylistsViewModel = hiltViewModel(),
    radioVm: RadioViewModel = hiltViewModel(),
    updateVm: UpdateViewModel = hiltViewModel(),
    catalogVm: CatalogViewModel = hiltViewModel(),
    crashVm: CrashLogViewModel = hiltViewModel()
) {
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()
    val currentSource by viewModel.currentSource.collectAsStateWithLifecycle()
    val likedTrackIds by viewModel.likedTrackIds.collectAsStateWithLifecycle()
    val streamQuality by viewModel.streamQuality.collectAsStateWithLifecycle()
    val linkState by viewModel.linkState.collectAsStateWithLifecycle()
    val catalogStack by catalogVm.stack.collectAsStateWithLifecycle()
    val likedAlbumIds by catalogVm.likedAlbumIds.collectAsStateWithLifecycle()
    val radioStations by radioVm.stations.collectAsStateWithLifecycle()
    // Progress ticks 10× a second: the State is handed out as `{ progressState.value }` and read only where
    // it is drawn, so nothing here recomposes on a tick
    val progressState = viewModel.progress.collectAsStateWithLifecycle()
    val progress = remember(progressState) { { progressState.value } }

    // The library keeps up with the official app while the app is on the screen
    LifecycleStartEffect(viewModel) {
        viewModel.onAppShown()
        onStopOrDispose { viewModel.onAppHidden() }
    }

    val now = NowPlaying(currentTrack, isPlaying, isBuffering, currentSource, likedTrackIds)
    LaunchedEffect(launch) { viewModel.applyStartMusic(launch) }
    val animationMode by viewModel.animationMode.collectAsStateWithLifecycle()
    var showCrashLog by remember { mutableStateOf(false) }
    var shareTrack by remember { mutableStateOf<TrackDetailsDto?>(null) }
    var trackMenu by remember { mutableStateOf<TrackMenuRequest?>(null) }
    val trackMenuLauncher = remember {
        TrackMenuLauncher { track, playlist -> trackMenu = TrackMenuRequest(track, playlist, pickPlaylist = false) }
    }
    val catalogActions = remember(catalogVm, viewModel) {
        CatalogActions(
            onBack = { catalogVm.back() },
            onRetry = { catalogVm.retry() },
            onOpenArtist = { id, name -> catalogVm.openArtist(id, name) },
            onOpenAlbum = { id, title -> catalogVm.openAlbum(id, title) },
            onPlay = { tracks, trackId, shuffle -> catalogVm.play(tracks, trackId, shuffle) },
            onToggleLike = { viewModel.toggleLike(it) },
            onDownloadAlbum = { catalogVm.downloadAlbum(it) },
            onRemoveAlbum = { catalogVm.removeAlbumFromDevice(it) },
            onToggleAlbumLike = { catalogVm.toggleAlbumLike(it) }
        )
    }
    PrefetchCovers(viewModel, currentTrack)

    val isLandscape = com.korenskoy.yandexmusic.utils.isLandscapeWindow()

    // One tint for the whole app: the playing cover, or the station's brand colours on air
    val autoLite = rememberHiFiLite()
    val lite = when (animationMode) {
        AnimationMode.FULL -> false
        AnimationMode.MINIMUM -> true
        else -> autoLite
    }
    val stationTint = remember(currentTrack?.idString, radioStations) {
        val track = currentTrack
        if (track?.isRadio != true) null
        else radioStations.firstOrNull { it.id == track.idString.removePrefix("radio_") }?.let {
            ArtworkTint(Color(TintMath.normalize(it.brandColorStart.toInt())), Color(TintMath.normalize(it.brandColorEnd.toInt())))
        }
    }
    val coverForTint = if (currentTrack?.isRadio == true) null else currentTrack?.coverUri.toCoverUrl(CoverSize.Small)
    val appTint = rememberArtworkTint(coverForTint, stationTint)
    val sideInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val snackbar = remember { SnackbarHostState() }
    val aiMarks by viewModel.aiMarks.collectAsStateWithLifecycle()
    val aiMarksUi = remember(aiMarks) { com.korenskoy.yandexmusic.presentation.hifi.AiMarksUi(aiMarks, viewModel::wantAiMark, viewModel::unwantAiMark) }
    // Back on the one screen: the app goes to the background and the music plays on
    val activity = androidx.activity.compose.LocalActivity.current

    // From a playing track to its artist's or album's page: the page opens over the car; a track of several
    // artists asks which one first
    var artistChoice by remember { mutableStateOf<TrackDetailsDto?>(null) }
    val trackLinks = remember(catalogVm) {
        com.korenskoy.yandexmusic.presentation.hifi.TrackLinks(
            onArtist = { track ->
                val withPages = track.artists.filter { it.idString != null }
                if (withPages.size == 1) catalogVm.openArtist(withPages[0].idString!!, withPages[0].name.orEmpty()) else artistChoice = track
            },
            onAlbum = { track ->
                val album = track.albums.firstOrNull()
                val id = (album?.id as? kotlinx.serialization.json.JsonPrimitive)?.content
                if (album != null && id != null) catalogVm.openAlbum(id, album.title.orEmpty())
            }
        )
    }
    artistChoice?.let { track ->
        com.korenskoy.yandexmusic.presentation.hifi.ArtistChoiceDialog(
            track,
            onPick = { id, name ->
                artistChoice = null
                catalogVm.openArtist(id, name)
            },
            onDismiss = { artistChoice = null }
        )
    }

    CompositionLocalProvider(
        com.korenskoy.yandexmusic.presentation.hifi.LocalTrackLinks provides trackLinks,
        LocalStreamQuality provides streamQuality,
        LocalLinkState provides linkState,
        LocalTrackMenu provides trackMenuLauncher,
        LocalAiMarks provides aiMarksUi,
        LocalLyrics provides viewModel.lyricsUi,
        LocalHiFiLite provides lite,
        LocalArtworkTint provides appTint
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // An artist or album page covers the car until Back closes it. Pages slide in from the right as they
            // open and back out to the right on Back
            val depth = catalogStack.size
            AnimatedContent(
                targetState = depth to catalogStack.lastOrNull()?.takeIf { depth > 0 },
                contentKey = { (_, page) -> page?.page },
                transitionSpec = { catalogTransition(forward = targetState.first > initialState.first, lite = lite) },
                label = "catalog_page",
                modifier = Modifier.fillMaxSize()
            ) { (_, catalogTop) ->
                if (catalogTop != null) {
                    Box(Modifier.fillMaxSize()) {
                        HiFiBackdrop(coverUrl = coverForTint)
                        AppScale(windowDensity()) {
                            Box(Modifier.fillMaxSize().windowInsetsPadding(sideInsets)) {
                                val albumId = (catalogTop.page as? CatalogPage.Album)?.id
                                val albumOffline by remember(albumId) {
                                    albumId?.let(catalogVm::offlineState) ?: kotlinx.coroutines.flow.flowOf(OfflineState.None)
                                }.collectAsStateWithLifecycle(OfflineState.None)
                                val downloadedIds by viewModel.downloadedTrackIds.collectAsStateWithLifecycle()
                                CatalogPageScreen(
                                    state = catalogTop,
                                    currentTrackId = now.trackId,
                                    isPlaying = isPlaying,
                                    likedTrackIds = likedTrackIds,
                                    contentBottom = 24.dp,
                                    actions = catalogActions,
                                    downloadedTrackIds = downloadedIds,
                                    offline = albumOffline,
                                    albumLiked = catalogTop.album?.idString?.let { it in likedAlbumIds } == true
                                )
                            }
                        }
                    }
                } else {
                    CarTab(
                        viewModel, radioVm, now, progress, isLandscape,
                        onExit = { activity?.moveTaskToBack(true) },
                        accountVm = accountVm, updateVm = updateVm, crashVm = crashVm,
                        onOpenCrashLog = { showCrashLog = true },
                        onAddAccount = onNavigateToAuth,
                        playlistsVm = playlistsVm,
                        searchVm = searchVm,
                        catalogVm = catalogVm,
                        onShare = { shareTrack = it }
                    )
                }
            }

            // Playback and playlist errors ("no connection", "station unavailable"), above the sources
            val lifecycleOwner = LocalLifecycleOwner.current
            val resources = LocalResources.current
            LaunchedEffect(lifecycleOwner) {
                // Collected only while visible, so a message raised in the background falls back to a toast
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    merge(
                        viewModel.playbackMessages,
                        playlistsVm.messages,
                        catalogVm.messages.map { resources.getString(it) },
                        viewModel.trackMessages.map { it.text(resources) }
                    ).collect { snackbar.showSnackbar(it) }
                }
            }
            // A wave by a track has started: say so, and offer to undo it
            val undoLabel = stringResource(com.korenskoy.yandexmusic.R.string.action_undo)
            LaunchedEffect(lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    viewModel.trackWaveStarted.collect { seed ->
                        launch {
                            val result = snackbar.showSnackbar(
                                message = resources.getString(com.korenskoy.yandexmusic.R.string.wave_by_track_started, seed.title.orEmpty()),
                                actionLabel = undoLabel,
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) viewModel.undoTrackWave()
                        }
                    }
                }
            }
            // The message sits right above the big source dock, never over it
            MainSnackbarHost(snackbar = snackbar, isLandscape = isLandscape, modifier = Modifier.align(Alignment.BottomCenter))

            if (showCrashLog) CrashLogHost(crashVm) { showCrashLog = false }
            shareTrack?.let { target -> com.korenskoy.yandexmusic.presentation.player.ShareTrackDialog(target) { shareTrack = null } }
            trackMenu?.let { request ->
                TrackMenuHost(
                    request, viewModel, playlistsVm, catalogVm, likedTrackIds, snackbar,
                    onDismiss = { trackMenu = null },
                    onLeavePlayer = { },
                    onShare = { shareTrack = it }
                )
            }
            UpdateHost(updateVm)
        }
    }
}

/** A catalog page slides a fifth of the way in from the right and fades in; Back mirrors it. */
private fun catalogTransition(forward: Boolean, lite: Boolean): ContentTransform =
    if (lite) {
        fadeIn(HiFiMotion.quick()) togetherWith fadeOut(HiFiMotion.quick())
    } else {
        val dir = if (forward) 1 else -1
        (androidx.compose.animation.slideInHorizontally(HiFiMotion.large()) { it * dir / 5 } + fadeIn(HiFiMotion.standard())) togetherWith
            (androidx.compose.animation.slideOutHorizontally(HiFiMotion.standard()) { -it * dir / 5 } + fadeOut(HiFiMotion.quick()))
    }

/**
 * Covers are fetched before they are needed: the playing track and the next two (player and small
 * size), and the wave's "next up" cards — opening the player or moving on finds them ready.
 */
@Composable
private fun PrefetchCovers(viewModel: MainViewModel, track: TrackDetailsDto?) {
    val context = LocalContext.current
    val queue by viewModel.currentPlaylist.collectAsStateWithLifecycle()
    val wavePreview by viewModel.wavePreview.collectAsStateWithLifecycle()
    val ahead = remember(queue, track?.idString) { listOfNotNull(track) + upcomingOf(queue, track?.idString, limit = 2) }
    LaunchedEffect(ahead) {
        com.korenskoy.yandexmusic.utils.prefetchCovers(context, ahead, listOf(CoverSize.Large, CoverSize.Small))
    }
    LaunchedEffect(wavePreview) {
        com.korenskoy.yandexmusic.utils.prefetchCovers(context, wavePreview.take(5), listOf(CoverSize.Medium))
    }
}

/** Snackbar overlay positioned above the car's source dock. */
@Composable
private fun MainSnackbarHost(
    snackbar: SnackbarHostState,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val bars = WindowInsets.safeDrawing.asPaddingValues()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val snackBottom = com.korenskoy.yandexmusic.presentation.car.carDockClearance(
            maxWidth - bars.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) -
                bars.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
            maxHeight - bars.calculateTopPadding() - bars.calculateBottomPadding(),
            isLandscape,
            com.korenskoy.yandexmusic.presentation.car.currentInterfaceScale()
        )
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom))
                .padding(bottom = snackBottom)
        ) { data ->
            HiFiSnackbar(
                message = data.visuals.message,
                actionLabel = data.visuals.actionLabel,
                onAction = { data.performAction() }
            )
        }
    }
}
