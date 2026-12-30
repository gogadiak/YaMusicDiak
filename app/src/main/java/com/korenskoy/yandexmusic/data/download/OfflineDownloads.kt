package com.korenskoy.yandexmusic.data.download

import kotlinx.coroutines.flow.first
import android.util.Log
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.network.TrackDownloadManager
import com.korenskoy.yandexmusic.data.repository.LibraryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What is on the device: a like downloads a track (see [DownloadScheduler]), taking it back removes the file. A track
 * downloaded by hand up to 1.0.4 with an album or a playlist stays with them.
 */
@Singleton
class OfflineDownloads @Inject constructor(
    private val collections: OfflineCollections,
    private val downloads: TrackDownloadManager,
    private val library: LibraryRepository
) {
    /** «Скачанные»: what plays without a connection, the liked tracks first. */
    fun downloadedNow(): List<TrackDetailsDto> =
        OfflineRules.downloadedTracks(library.likedTracks.value, collections.all.value, downloads.downloadedTrackIds.value)

    fun keptTrackIds(): Set<String> = collections.keptTrackIds()

    /** The heart taken back: out of the tracks downloaded one by one, and off the device unless an album keeps it. */
    suspend fun onLikeTakenBack(trackId: String) {
        val singles = collections.get(OfflineCollection.SINGLES_KEY)
        if (singles != null && trackId in singles.trackIds) {
            val rest = singles.tracks.filterNot { it.idString == trackId }
            if (rest.isEmpty()) collections.remove(singles.key) else collections.save(singles.copy(tracks = rest))
        }
        deleteUnkept(listOf(trackId))
    }

    /** «Очистить»: every download is gone, so nothing is kept any more. */
    suspend fun forgetAll() = collections.clear()

    /** Takes the files of [candidates] off the device, but for the liked ones and those of a kept playlist or album. */
    suspend fun deleteUnkept(candidates: Collection<String>) {
        val liked = library.likedTracks.value.mapTo(mutableSetOf()) { it.idString }
        val stillKept = OfflineRules.kept(collections.all.value, liked)
        OfflineRules.toDelete(candidates, stillKept).forEach { id ->
            runCatching { downloads.removeTrack(id) }.onFailure { Log.w(TAG, "Not removed: $id", it) }
        }
    }

    private companion object {
        const val TAG = "OfflineDownloads"
    }
}
