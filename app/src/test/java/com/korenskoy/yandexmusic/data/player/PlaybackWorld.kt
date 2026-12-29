package com.korenskoy.yandexmusic.data.player

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import com.korenskoy.yandexmusic.data.account.AccountSessionManager
import com.korenskoy.yandexmusic.data.ai.AiMarks
import com.korenskoy.yandexmusic.data.cache.PlaybackSnapshot
import com.korenskoy.yandexmusic.data.cache.PlaybackStateStore
import com.korenskoy.yandexmusic.data.cache.PlaylistCacheManager
import com.korenskoy.yandexmusic.data.censor.CensorBypassRepository
import com.korenskoy.yandexmusic.data.download.AutoDownloadBaseline
import com.korenskoy.yandexmusic.data.download.DownloadScheduler
import com.korenskoy.yandexmusic.data.download.OfflineCollections
import com.korenskoy.yandexmusic.data.download.OfflineDownloads
import com.korenskoy.yandexmusic.data.download.OfflineSync
import com.korenskoy.yandexmusic.data.dto.LibraryTrackDto
import com.korenskoy.yandexmusic.data.dto.ResponseWrapper
import com.korenskoy.yandexmusic.data.dto.RotorSequenceItemDto
import com.korenskoy.yandexmusic.data.dto.RotorSessionNewRequest
import com.korenskoy.yandexmusic.data.dto.RotorSessionResponseDto
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.dto.TracksResponseDto
import com.korenskoy.yandexmusic.data.network.NetworkMonitor
import com.korenskoy.yandexmusic.data.network.TrackDownloadManager
import com.korenskoy.yandexmusic.data.network.TrackPreloadManager
import com.korenskoy.yandexmusic.data.network.YandexMusicApi
import com.korenskoy.yandexmusic.data.repository.LibraryRepository
import com.korenskoy.yandexmusic.data.repository.LikedAlbumsRepository
import com.korenskoy.yandexmusic.data.repository.RadioRepository
import com.korenskoy.yandexmusic.data.repository.SettingsRepositoryImpl
import com.korenskoy.yandexmusic.data.repository.UserPlaylistsRepository
import com.korenskoy.yandexmusic.data.reserve.ProtectedCacheWindow
import com.korenskoy.yandexmusic.data.reserve.RoadReserve
import com.korenskoy.yandexmusic.data.wave.WaveHistoryStore
import com.korenskoy.yandexmusic.data.wave.WaveTuningStore
import com.korenskoy.yandexmusic.domain.model.UserAccount
import com.korenskoy.yandexmusic.domain.repository.AuthRepository
import com.korenskoy.yandexmusic.domain.repository.PlaybackFailure
import com.korenskoy.yandexmusic.domain.repository.PlayerRepository
import com.korenskoy.yandexmusic.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File
import java.lang.reflect.Proxy

/**
 * The real [PlaybackController] with its real stores on the test's disk; only the sound ([FakePlayer]), the server
 * and the settings are stand-ins. Runs with the main looper on its own thread (LooperMode INSTRUMENTATION_TEST), so a
 * test waits for the state itself ([awaitState]).
 */
internal class PlaybackWorld {
    val context: Application = ApplicationProvider.getApplicationContext()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }
    private val account = UserAccount(uid = "42001", login = "driver", token = "t", hasPlus = true, plusCheckedAt = 1L)
    private val auth = FakeAuth(account)

    val userFolder: String = account.folderName
    val cache = PlaylistCacheManager(context, json)
    val sessions = PlaybackStateStore(context, json)
    /** The sound of the running process: a new one for every [startApp]. */
    var player = FakePlayer()
        private set
    /** Albums and single tracks downloaded, whether liked or not. */
    val collections = OfflineCollections(context)
    val stations = RadioRepository(context)
    private val api = WaveApi()
    /** The likes, as the running process holds them. */
    lateinit var library: LibraryRepository
        private set
    lateinit var offline: OfflineDownloads
        private set
    private lateinit var monitor: NetworkMonitor
    private var serverLikes: List<String> = emptyList()
    /** What the wave's server offers. */
    var waveOffers: List<TrackDetailsDto> = emptyList()

    fun track(id: String) = TrackDetailsDto(id = JsonPrimitive(id), title = "Track $id")

    /** Its file lies where the app keeps its downloads. */
    fun putOnDevice(id: String) {
        val dir = File(context.filesDir, "tracks").apply { mkdirs() }
        File(dir, "$id.mp3").writeBytes(ByteArray(32) { 1 })
    }

    /** Robolectric's network says nothing of the internet until told: no connection is the start. */
    fun setOnline(online: Boolean) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val network = checkNotNull(manager.activeNetwork)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        if (online) shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(manager).setNetworkCapabilities(network, capabilities)
        shadowOf(manager).networkCallbacks.toList().forEach { if (online) it.onAvailable(network) else it.onLost(network) }
    }

    /** The app's process has just started: no window, the saved session read. */
    suspend fun startApp(): PlaybackController {
        player = FakePlayer()
        val controller = onMain { newController() }
        controller.awaitRestoredSession()
        return controller
    }

    fun isOnDevice(id: String): Boolean = File(context.filesDir, "tracks/$id.mp3").exists()

    /** The file leaves the disk in the background. */
    suspend fun awaitGone(id: String) = withTimeout(NEVER_MS) { while (isOnDevice(id)) yield() }

    /** The heart of the running [app], with the settings as they are on a fresh install. */
    fun heartOf(app: PlaybackController) =
        TrackReactions(library, stations, app, DownloadScheduler(context, monitor), SettingsRepositoryImpl(context), offline)

    /** The likes as the server has them now, brought to the running [app]. */
    suspend fun syncLikes(app: PlaybackController, onServer: List<String>) {
        serverLikes = onServer
        val playlists = UserPlaylistsRepository(api, auth, library, cache)
        AccountSessionManager(
            api, auth, settings(), app, library, playlists, LikedAlbumsRepository(api, auth, library, cache), monitor, cache,
            TrackDownloadManager(context, OkHttpClient()), DownloadScheduler(context, monitor), offline,
            OfflineSync(offline, collections, playlists), AutoDownloadBaseline(context), { OkHttpClient() }
        ).syncLikes()
    }

    /** The session on the disk once it is as [wanted]: it is written in the background. */
    suspend fun savedSession(wanted: (PlaybackSnapshot) -> Boolean): PlaybackSnapshot = withTimeout(NEVER_MS) {
        var saved = sessions.load()
        while (saved == null || !wanted(saved)) {
            yield()
            saved = sessions.load()
        }
        saved
    }

    private fun newController(): PlaybackController {
        val client = OkHttpClient()
        val downloads = TrackDownloadManager(context, client)
        val soundMode = SoundMode(flowOf(false), {}, { true })
        monitor = NetworkMonitor(context)
        library = LibraryRepository(api, auth, cache)
        offline = OfflineDownloads(context, collections, downloads, library, settings(), AutoDownloadBaseline(context))
        return PlaybackController(
            context = context,
            api = api,
            authRepository = auth,
            playerRepository = player,
            downloadManager = downloads,
            preloadManager = TrackPreloadManager(api, downloads, client, auth, soundMode, monitor::isCurrentlyConnected),
            cacheManager = cache,
            radioRepository = stations,
            stateStore = sessions,
            settingsRepository = settings(),
            networkMonitor = monitor,
            reserve = RoadReserve(context, client, json),
            journal = PlaybackJournal(now = { 10_000L }),
            aiMarks = AiMarks({ AiMarks.Answer.None }, null),
            censorBypass = CensorBypassRepository(),
            audioFocusBridge = AudioFocusBridge(context),
            waveTuningStore = WaveTuningStore(context),
            waveHistoryStore = WaveHistoryStore(context),
            protectedWindow = ProtectedCacheWindow(),
            soundMode = soundMode,
            library = library,
            offline = offline
        )
    }

    private fun settings(): SettingsRepository = standIn { name, type ->
        when {
            name == "getCrossfadeSeconds" || name == "getRoadReserveMb" -> flowOf(0)
            Flow::class.java.isAssignableFrom(type) -> flowOf(false)
            else -> throw UnsupportedOperationException(name)
        }
    }

    private inner class WaveApi : YandexMusicApi by standIn({ name, _ -> throw UnsupportedOperationException(name) }) {
        override suspend fun likeTrack(userId: String, trackIds: String) = ResponseWrapper<JsonElement>(result = JsonPrimitive("ok"))
        override suspend fun unlikeTrack(userId: String, trackIds: String) = ResponseWrapper<JsonElement>(result = JsonPrimitive("ok"))

        override suspend fun getLikedTracks(userId: String, richTracks: Boolean) =
            ResponseWrapper(result = TracksResponseDto(directTracks = serverLikes.map { LibraryTrackDto(id = JsonPrimitive(it)) }))

        override suspend fun createRotorSession(body: RotorSessionNewRequest): ResponseWrapper<RotorSessionResponseDto> =
            ResponseWrapper(
                result = RotorSessionResponseDto(
                    radioSessionId = "session", batchId = "batch", sequence = waveOffers.map { RotorSequenceItemDto(track = it) }
                )
            )
    }

    companion object {
        /** A bound for a state that never comes: the test fails instead of hanging. */
        private const val NEVER_MS = 15_000L

        suspend fun <T> onMain(block: suspend () -> T): T = withContext(Dispatchers.Main) { block() }

        suspend fun <T> Flow<T>.awaitState(wanted: (T) -> Boolean): T = withTimeout(NEVER_MS) { first(wanted) }

        private inline fun <reified T> standIn(crossinline answer: (String, Class<*>) -> Any?): T =
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { self, method, args ->
                when (method.name) {
                    "toString" -> "Stand-in ${T::class.java.simpleName}"
                    "hashCode" -> System.identityHashCode(self)
                    "equals" -> self === args?.firstOrNull()
                    else -> answer(method.name, method.returnType)
                }
            } as T
    }

    /** Sounds the moment it is asked to. */
    class FakePlayer : PlayerRepository {
        override val currentTrackId = MutableStateFlow<String?>(null)
        override val isPlaying = MutableStateFlow(false)
        override val isBuffering = MutableStateFlow(false)
        override val soundingTrackId = MutableStateFlow<String?>(null)
        override val progress = MutableStateFlow(0L)
        override val trackEndedEvent = MutableSharedFlow<Unit>()
        override val prepareNextTrackEvent = MutableSharedFlow<Unit>()
        override val skipNextEvent = MutableSharedFlow<Unit>()
        override val skipPrevEvent = MutableSharedFlow<Unit>()
        override val playbackErrorEvent = MutableSharedFlow<PlaybackFailure>()
        /** Data comes over the network, whether it sounds or not. */
        val streamOpen = MutableStateFlow(false)
        override val activePlayerState: StateFlow<ExoPlayer> = MutableStateFlow(standIn { name, _ -> throw UnsupportedOperationException(name) })

        override fun playTrack(
            trackId: String, url: String, title: String?, artist: String?, coverUrl: String?, crossfade: Boolean, startPositionMs: Long, albumTitle: String?
        ) {
            currentTrackId.value = trackId
            progress.value = startPositionMs
            isPlaying.value = true
            soundingTrackId.value = trackId
            streamOpen.value = url.startsWith("http")
        }

        override fun closeStream() {
            streamOpen.value = false
        }

        override fun pause() {
            isPlaying.value = false
            soundingTrackId.value = null
        }

        override fun resume(): Boolean {
            isPlaying.value = currentTrackId.value != null
            soundingTrackId.value = currentTrackId.value
            return isPlaying.value
        }

        override fun stop() {
            pause()
            currentTrackId.value = null
        }

        override fun seekTo(position: Long) {
            progress.value = position
        }

        override fun prepareNextTrack(trackId: String, url: String, title: String?, artist: String?, coverUrl: String?, albumTitle: String?) = Unit
        override fun setTrackGains(gains: Map<String, Float>) = Unit
        override fun dropStandby() = Unit
        override fun fadeOutAndPause(durationMs: Long) = pause()
        override fun setDucked(ducked: Boolean) = Unit
        override fun setCrossfadeDuration(durationMs: Long) = Unit
        override fun triggerSkipNext() = Unit
        override fun triggerSkipPrev() = Unit
        override fun release() = Unit
        override fun getPlayer(): Player = activePlayerState.value
    }

    private class FakeAuth(account: UserAccount) : AuthRepository {
        override val activeAccount = MutableStateFlow<UserAccount?>(account)
        override val allAccounts = MutableStateFlow(listOf(account))
        override val defaultAccountUid = MutableStateFlow<String?>(account.uid)
        override fun getToken(): String? = activeAccount.value?.token
        override fun saveToken(token: String) = Unit
        override fun isAuthorized(): Flow<Boolean> = flowOf(true)
        override fun clearToken() = Unit
        override fun getActiveAccount(): UserAccount? = activeAccount.value
        override fun getAllAccounts(): List<UserAccount> = allAccounts.value
        override fun saveOrUpdateAccount(account: UserAccount) = Unit
        override fun switchAccount(uid: String): Boolean = false
        override fun removeAccount(uid: String): UserAccount? = null
        override fun clearAllAccounts() = Unit
        override fun getDefaultAccountUid(): String? = defaultAccountUid.value
        override fun setDefaultAccountUid(uid: String?) = Unit
    }
}
