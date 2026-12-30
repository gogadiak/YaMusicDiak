package com.korenskoy.yandexmusic.data.download

import android.content.Context
import android.util.Log
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * An album, a playlist or single tracks ([SINGLES_KEY]) downloaded by hand up to 1.0.4. New ones are not made: a like
 * downloads. What was downloaded then stays on the device and plays on.
 */
@Serializable
data class OfflineCollection(
    /** "playlist:<owner>:<kind>", "album:<id>" or [SINGLES_KEY]. */
    val key: String,
    val title: String,
    val coverUri: String? = null,
    val tracks: List<TrackDetailsDto> = emptyList()
) {
    val trackIds: List<String> get() = tracks.map { it.idString }

    companion object {
        const val SINGLES_KEY = "tracks:singles"
    }
}

/** The rules of what stays on the device, kept pure so they are tested without Android. */
object OfflineRules {

    /** A downloaded track stays while it is liked or in any kept playlist or album. */
    fun kept(collections: List<OfflineCollection>, liked: Set<String>): Set<String> =
        liked + collections.flatMap { it.trackIds }

    /** Of [candidates], the files that nothing keeps any more. */
    fun toDelete(candidates: Collection<String>, stillKept: Set<String>): List<String> =
        candidates.filter { it !in stillKept }.distinct()

    /** "Скачанные": liked tracks first, in the library's order, then the playlists' — only what is on the device. */
    fun downloadedTracks(liked: List<TrackDetailsDto>, collections: List<OfflineCollection>, downloaded: Set<String>): List<TrackDetailsDto> =
        (liked + collections.flatMap { it.tracks }).distinctBy { it.idString }.filter { it.idString in downloaded }
}

/** What was downloaded by hand, in one small JSON file of the app. */
@Singleton
class OfflineCollections(private val file: File) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(File(context.filesDir, "offline_collections.json"))

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val serializer = ListSerializer(OfflineCollection.serializer())
    private val mutex = Mutex()

    private val _all = MutableStateFlow(read())
    val all: StateFlow<List<OfflineCollection>> = _all.asStateFlow()

    fun get(key: String): OfflineCollection? = _all.value.firstOrNull { it.key == key }

    /** Every track some kept playlist or album holds. */
    fun keptTrackIds(): Set<String> = _all.value.flatMapTo(mutableSetOf()) { it.trackIds }

    /** Adds the collection, or replaces the one with the same key (keeping its place). */
    suspend fun save(collection: OfflineCollection) = mutex.withLock {
        val now = _all.value
        val next = if (now.any { it.key == collection.key }) now.map { if (it.key == collection.key) collection else it } else now + collection
        write(next)
    }

    suspend fun remove(key: String): OfflineCollection? = mutex.withLock {
        val removed = get(key) ?: return@withLock null
        write(_all.value.filter { it.key != key })
        removed
    }

    suspend fun clear() = mutex.withLock { write(emptyList()) }

    private suspend fun write(list: List<OfflineCollection>) {
        _all.value = list
        withContext(Dispatchers.IO) {
            runCatching {
                val tmp = File(file.path + ".tmp")
                tmp.writeText(json.encodeToString(serializer, list))
                if (!tmp.renameTo(file)) {
                    file.delete()
                    tmp.renameTo(file)
                }
            }.onFailure { Log.w(TAG, "Kept playlists not saved", it) }
        }
    }

    private fun read(): List<OfflineCollection> = runCatching {
        if (file.exists()) json.decodeFromString(serializer, file.readText()) else emptyList()
    }.onFailure { Log.w(TAG, "Kept playlists not read", it) }.getOrDefault(emptyList())

    private companion object {
        const val TAG = "OfflineCollections"
    }
}
