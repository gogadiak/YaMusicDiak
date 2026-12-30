package com.korenskoy.yandexmusic.data.cache

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.korenskoy.yandexmusic.data.dto.AlbumDto
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline copy of the user's lists — likes, the wave queue, history — and the chart, in Room
 * ([CacheDatabase]). Each track's metadata is stored once; a list is rewritten in a single transaction. Lists are
 * per account folder, so accounts never see each other's data.
 */
@Singleton
class PlaylistCacheManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val database by lazy { CacheDatabase.get(context) }

    fun sanitizeUserFolder(name: String): String {
        val sanitized = name.replace(Regex("[^a-zA-Z0-9а-яА-Я_-]"), "_").trim('_')
        return sanitized.ifBlank { "default" }.take(50)
    }

    // --- Per-user lists ---

    suspend fun saveLikedTracks(userFolder: String, tracks: List<TrackDetailsDto>) =
        saveList(sanitizeUserFolder(userFolder), LIKED, tracks)

    suspend fun loadLikedTracks(userFolder: String): List<TrackDetailsDto> =
        loadList(sanitizeUserFolder(userFolder), LIKED)

    /** Server revision of the likes list the cached tracks correspond to (incremental sync). */
    suspend fun saveLikesRevision(userFolder: String, revision: Int) =
        putValue(sanitizeUserFolder(userFolder), LIKES_REVISION, revision.toString())

    /** Whether the liked tracks' details were fetched with loudness and the explicit mark. */
    suspend fun likesMetaIsCurrent(userFolder: String): Boolean =
        getValue(sanitizeUserFolder(userFolder), LIKES_META) == LIKES_META_VERSION

    suspend fun markLikesMetaCurrent(userFolder: String) =
        putValue(sanitizeUserFolder(userFolder), LIKES_META, LIKES_META_VERSION)

    suspend fun loadLikesRevision(userFolder: String): Int? =
        getValue(sanitizeUserFolder(userFolder), LIKES_REVISION)?.toIntOrNull()

    /** Albums in the collection, without their tracks. */
    suspend fun saveLikedAlbums(userFolder: String, albums: List<AlbumDto>) =
        putValue(sanitizeUserFolder(userFolder), LIKED_ALBUMS, json.encodeToString(albums))

    suspend fun loadLikedAlbums(userFolder: String): List<AlbumDto> =
        getValue(sanitizeUserFolder(userFolder), LIKED_ALBUMS)
            ?.let { runCatching { json.decodeFromString<List<AlbumDto>>(it) }.getOrNull() }
            .orEmpty()

    suspend fun saveWaveQueue(userFolder: String, tracks: List<TrackDetailsDto>) =
        saveList(sanitizeUserFolder(userFolder), WAVE, tracks)

    suspend fun loadWaveQueue(userFolder: String): List<TrackDetailsDto> =
        loadList(sanitizeUserFolder(userFolder), WAVE)

    /** Listening history: ids only, the tracks themselves need not be cached. */
    suspend fun saveRecentTrackIds(userFolder: String, trackIds: List<String>) {
        val owner = sanitizeUserFolder(userFolder)
        io {
            database.withTransaction {
                dao().deleteList(owner, RECENT)
                dao().insertItems(trackIds.mapIndexed { i, id -> ListItemEntity(owner, RECENT, i, id) })
            }
        }
    }

    suspend fun loadRecentTrackIds(userFolder: String): List<String> =
        io { dao().loadIds(sanitizeUserFolder(userFolder), RECENT) }.orEmpty()

    /** Likes and dislikes that have not reached the server yet, in their saved form. */
    suspend fun savePendingReactions(userFolder: String, reactions: List<String>) {
        val owner = sanitizeUserFolder(userFolder)
        io {
            database.withTransaction {
                dao().deleteList(owner, PENDING_REACTIONS)
                dao().insertItems(reactions.mapIndexed { i, saved -> ListItemEntity(owner, PENDING_REACTIONS, i, saved) })
            }
        }
    }

    suspend fun loadPendingReactions(userFolder: String): List<String> =
        io { dao().loadIds(sanitizeUserFolder(userFolder), PENDING_REACTIONS) }.orEmpty()

    suspend fun clearUserCache(userFolder: String): Boolean {
        val owner = sanitizeUserFolder(userFolder)
        return io {
            dao().deleteOwner(owner)
        } ?: false
    }

    // --- The chart, the same for every account ---

    suspend fun saveTopChart(tracks: List<TrackDetailsDto>) = saveList(CacheDatabase.SHARED, TOP_CHART, tracks)
    suspend fun loadTopChart(): List<TrackDetailsDto> = loadList(CacheDatabase.SHARED, TOP_CHART)

    // --- Helpers ---

    private suspend fun saveList(owner: String, list: String, tracks: List<TrackDetailsDto>) {
        io { replaceList(owner, list, tracks) }
    }

    private suspend fun replaceList(owner: String, list: String, tracks: List<TrackDetailsDto>) {
        val entities = tracks.distinctBy { it.idString }.map { TrackEntity(it.idString, json.encodeToString(it)) }
        dao().replaceList(owner, list, entities, tracks.map { it.idString })
    }

    private suspend fun loadList(owner: String, list: String): List<TrackDetailsDto> = io {
        dao().loadTracks(owner, list).mapNotNull { runCatching { json.decodeFromString<TrackDetailsDto>(it) }.getOrNull() }
    }.orEmpty()

    private suspend fun putValue(owner: String, key: String, value: String) {
        io { dao().putValue(ValueEntity(owner, key, value)) }
    }

    private suspend fun getValue(owner: String, key: String): String? = io { dao().getValue(owner, key) }

    private fun dao() = database.dao()

    /** On the IO dispatcher; a storage error is logged, never thrown. */
    private suspend fun <T> io(block: suspend () -> T): T? = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cache operation failed", e)
            null
        }
    }

 

    private companion object {
        const val TAG = "PlaylistCache"
        const val LIKED = "liked"
        const val WAVE = "wave"
        const val RECENT = "recent"
        const val PENDING_REACTIONS = "pending_reactions"
        const val TOP_CHART = "top_chart"
        const val LIKES_REVISION = "likes_revision"
        const val LIKED_ALBUMS = "liked_albums"

        const val LIKES_META = "likes_meta"
        const val LIKES_META_VERSION = "2"
    }
}
