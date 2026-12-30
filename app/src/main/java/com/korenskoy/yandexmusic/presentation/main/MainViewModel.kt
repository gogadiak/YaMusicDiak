package com.korenskoy.yandexmusic.presentation.main

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.korenskoy.yandexmusic.domain.model.CarLayout
import com.korenskoy.yandexmusic.presentation.hifi.LyricsUi
import com.korenskoy.yandexmusic.data.lyrics.Lyrics
import android.content.res.Resources
import com.korenskoy.yandexmusic.data.ai.AiMarks
import com.korenskoy.yandexmusic.R
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableSharedFlow
import com.korenskoy.yandexmusic.data.download.OfflineDownloads
import com.korenskoy.yandexmusic.data.network.NetworkMonitor
import com.korenskoy.yandexmusic.data.player.TrackReactions
import com.korenskoy.yandexmusic.domain.model.CarUnderCover
import com.korenskoy.yandexmusic.domain.model.WaveTuning
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import com.korenskoy.yandexmusic.domain.model.StartMusic
import com.korenskoy.yandexmusic.domain.model.AnimationMode
import com.korenskoy.yandexmusic.data.player.LaunchMusic
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.korenskoy.yandexmusic.data.account.AccountSessionManager
import com.korenskoy.yandexmusic.data.account.LibrarySyncPolicy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.korenskoy.yandexmusic.data.download.DownloadQueueState
import com.korenskoy.yandexmusic.data.download.DownloadScheduler
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.network.TrackDownloadManager
import com.korenskoy.yandexmusic.data.player.PlaybackController
import com.korenskoy.yandexmusic.data.player.PlaylistSource
import com.korenskoy.yandexmusic.data.repository.LibraryRepository
import com.korenskoy.yandexmusic.domain.model.RepeatMode
import com.korenskoy.yandexmusic.domain.repository.AuthRepository
import com.korenskoy.yandexmusic.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Playback and the "Liked" library with its downloads and settings. Accounts, search, playlists, radio
 * and updates have their own ViewModels; data and the network live in the repositories.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val session: AccountSessionManager,
    private val playbackController: PlaybackController,
    private val settingsRepository: SettingsRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadManager: TrackDownloadManager,
    private val downloadScheduler: DownloadScheduler,
    networkMonitor: NetworkMonitor,
    private val reactions: TrackReactions,
    private val launchMusic: LaunchMusic,
    private val offline: OfflineDownloads,
    private val ai: AiMarks,
    lyrics: Lyrics
) : ViewModel() {

    val isAuthorized = authRepository.isAuthorized()
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepository.getToken() != null)

     val likedTrackIds: StateFlow<Set<String>> = libraryRepository.likedIds

    init {
        networkMonitor.isConnectedFlow
            .onEach { online -> if (online && libraryRepository.likesSyncFailed.value) loadLikedTracks() }
            .launchIn(viewModelScope)
    }

    val isDownloadingAll: StateFlow<Boolean> = downloadScheduler.isDownloadingAll
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val downloadAllState: StateFlow<DownloadQueueState> = downloadScheduler.downloadAllState
        .stateIn(viewModelScope, SharingStarted.Eagerly, DownloadQueueState.IDLE)
    val downloadedTrackIds: StateFlow<Set<String>> = downloadManager.downloadedTrackIds

    /** "Скачанные": liked tracks on the device, then the kept playlists' and albums'. */
    val downloadedTracks: StateFlow<List<TrackDetailsDto>> = offline.downloaded().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val steeringWheelOnLeft: StateFlow<Boolean> = settingsRepository.steeringWheelOnLeft
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_STEERING_WHEEL_ON_LEFT)
    val linkState = playbackController.linkState

    // endregion

    // region Playback state

    val currentSource: StateFlow<PlaylistSource> = playbackController.currentSource
    val currentPlaylist: StateFlow<List<TrackDetailsDto>> = playbackController.currentPlaylist
    val currentTrack: StateFlow<TrackDetailsDto?> = playbackController.currentTrack

    /** A message for the snackbar: a text and what goes into it (a track's title, a phrase). */
    data class UiMessage(@param:StringRes val text: Int, val args: List<String> = emptyList()) {
        fun text(resources: Resources): String = when (args.size) {
            0 -> resources.getString(text)
            1 -> resources.getString(text, args[0])
            2 -> resources.getString(text, args[0], args[1])
            else -> resources.getString(text, args[0], args[1], args[2])
        }
    }

    private val _trackMessages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val trackMessages: SharedFlow<UiMessage> = _trackMessages

    init {
        // «Скачать всю коллекцию» finished short of the collection: how many cannot be downloaded and why
        viewModelScope.launch {
            downloadScheduler.downloadAllOutcomes.collect { outcome ->
                _trackMessages.tryEmit(UiMessage(R.string.download_all_some_unavailable, listOf(outcome.done.toString(), outcome.failed.toString())))
            }
        }
    }

    val isPlaying: StateFlow<Boolean> = playbackController.isPlaying
    val isBuffering: StateFlow<Boolean> = playbackController.isBuffering
    val progress: StateFlow<Long> = playbackController.progress
    val wavePreview: StateFlow<List<TrackDetailsDto>> = playbackController.wavePreview
    val streamQuality: StateFlow<String?> = playbackController.streamQuality
    val playbackMessages: SharedFlow<String> = playbackController.messages

    // endregion

    init {
        viewModelScope.launch { session.refreshProfileIfIncomplete() }

        // Cached library instantly, then exactly one network sync per authorization
        viewModelScope.launch {
            session.loadCached()
            authRepository.isAuthorized().collect { isAuth ->
                if (isAuth) session.syncAll()
            }
        }
    }

    // region Library actions

    /** Pull-to-refresh: the whole library now — likes, playlists, albums (joins a sync already running). */
    fun loadLikedTracks() {
        session.syncLibraryNow()
    }

    private var whileShown: Job? = null

    /**
     * The app is on the screen: the library catches up with changes made in the official app, then keeps up
     * every few minutes (a head unit never closes the app). Nothing runs while the app is hidden.
     */
    fun onAppShown() {
        // Bought Plus on the phone, or it ran out: the app learns it when it comes back to the screen
        session.refreshPlusIfStale()
        whileShown?.cancel()
        whileShown = viewModelScope.launch {
            session.syncLibraryIfStale(LibrarySyncPolicy.ON_SHOW_MS)
            while (true) {
                delay(LibrarySyncPolicy.WHILE_SHOWN_MS)
                session.syncLibraryIfStale(LibrarySyncPolicy.WHILE_SHOWN_MS)
            }
        }
    }

    /** No Plus (the server said so): the app shows how to get it instead of the music. */
    val plusMissing: StateFlow<Boolean> = playbackController.plusMissing

    private val _plusChecking = MutableStateFlow(false)
    val plusChecking: StateFlow<Boolean> = _plusChecking.asStateFlow()

    /** «Проверить снова»: asks the server now. */
    fun recheckPlus() {
        if (_plusChecking.value) return
        viewModelScope.launch {
            _plusChecking.value = true
            try {
                session.refreshAccountStatus()
            } finally {
                _plusChecking.value = false
            }
        }
    }

    fun onAppHidden() {
        whileShown?.cancel()
        whileShown = null
    }

    /** The heart: a track's like, or a station's favourite (shared with the player in the notification). */
    fun toggleLike(track: TrackDetailsDto) = reactions.toggleLike(track)

    /** "Не нравится": a track leaves the wave and the next one plays; a station leaves the favourites. */
    fun dislikeTrack(track: TrackDetailsDto) = reactions.dislike(track)

    /** Offline downloads run in WorkManager: they continue after the app is closed. */
    fun downloadAllLikedTracks() {
        viewModelScope.launch {
            // Everything already here: said so, instead of a job that ends at once with nothing seen
            val liked = libraryRepository.likedTracks.value
            val allHere = withContext(Dispatchers.IO) {
                liked.isNotEmpty() && liked.all { downloadManager.isTrackDownloaded(it.idString) }
            }
            if (allHere) _trackMessages.tryEmit(UiMessage(R.string.download_all_nothing))
            else downloadScheduler.downloadAllLiked()
        }
    }

    /** Deletes the active user's downloads (except tracks other saved accounts liked) and reloads the lists. */
    fun clearMusicCache() = session.launch { clearMusicCache() }

    // endregion

    // region Playback: delegated to the process-wide PlaybackController

    fun playMyVibe() = playbackController.playMyVibe()

    fun playAllLikedTracks() {
        playbackController.playAllLikedTracks()
    }

    /** Everything on the device: liked tracks in the library's order, then kept playlists and albums. */
    fun playDownloaded() {
        val downloaded = downloadedTracks.value
        downloaded.firstOrNull()?.let {
            playbackController.playTrack(it.idString, downloaded, PlaylistSource.DOWNLOADED)
        }
    }

    fun playHits(shuffle: Boolean = true) {
        playbackController.playHits(libraryRepository.weeklyHits.value, shuffle)
    }

    fun playTrack(trackId: String, playlist: List<TrackDetailsDto>, source: PlaylistSource? = null) {
        playbackController.playTrack(trackId, playlist, source)
    }

    // region My Wave: tuning and a wave by a track

    val waveTuning: StateFlow<WaveTuning> = playbackController.waveTuning
    val waveSeed: StateFlow<TrackDetailsDto?> = playbackController.waveSeed
    val trackWaveStarted: Flow<TrackDetailsDto> = playbackController.trackWaveStarted

    fun setWaveTuning(tuning: WaveTuning) = playbackController.setWaveTuning(tuning)
    fun startTrackWave(track: TrackDetailsDto) {
        playbackController.startTrackWave(track)
    }
    fun returnToMyWave() = playbackController.returnToMyWave()
    fun undoTrackWave() = playbackController.undoTrackWave()

    // endregion

 

    /** Tracks Yandex marks as made with AI: id → its words. Shown always; passed over when [skipAi] is on. */
    val aiMarks: StateFlow<Map<String, String>> = ai.marks

    /** The words of tracks for the player and the car. */
    val lyricsUi = LyricsUi(known = lyrics::known, load = lyrics::of)
    val skipAi: StateFlow<Boolean> = settingsRepository.skipAi
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun wantAiMark(trackId: String) = ai.want(trackId)
    fun unwantAiMark(trackId: String) = ai.unwant(trackId)

    /** "Без ненормативной лексики": what is shown as coming next leaves out what will be passed over. */
    val skipExplicit: StateFlow<Boolean> = settingsRepository.skipExplicit
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val carClock: StateFlow<Boolean> = settingsRepository.carClock
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val carUnderCover: StateFlow<CarUnderCover> = settingsRepository.carUnderCover
        .stateIn(viewModelScope, SharingStarted.Eagerly, CarUnderCover.QUEUE)
    val carLayout: StateFlow<CarLayout> = settingsRepository.carLayout
        .stateIn(viewModelScope, SharingStarted.Eagerly, CarLayout.AUTO)
    val animationMode: StateFlow<AnimationMode?> = settingsRepository.animationMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * "Music on launch": once per opening of the app ([launch], see MainActivity), never over music that already plays.
     */
    val isSessionRestored: StateFlow<Boolean> = playbackController.isSessionRestored

    fun applyStartMusic(launch: Long) {
        if (!isAuthorized.value || !launchMusic.claim(launch)) return
        viewModelScope.launch {
            val mode = settingsRepository.startMusic.first()
            playbackController.awaitRestoredSession()
            if (mode == StartMusic.OFF || playbackController.isPlaying.value) return@launch
            when (mode) {
                StartMusic.CONTINUE -> playbackController.play()
                StartMusic.WAVE -> if (playbackController.currentSource.value == PlaylistSource.VIBE && playbackController.currentTrack.value != null) {
                    playbackController.play()
                } else {
                    playbackController.playMyVibe()
                }
                StartMusic.OFF -> Unit
            }
        }
    }

    // endregion

    fun playNext() = playbackController.playNext()

    fun playPrev() = playbackController.playPrev()

    /** "Перемешано" in the car's "Любимое". */
    val shuffled: StateFlow<Boolean> = playbackController.shuffled
    fun toggleShuffle() = playbackController.toggleShuffle()

    val repeatMode: StateFlow<RepeatMode> = playbackController.repeatMode
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun enqueueNext(track: TrackDetailsDto) = playbackController.enqueueNext(track)

    // endregion
}
