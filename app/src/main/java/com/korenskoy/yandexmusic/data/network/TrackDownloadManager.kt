package com.korenskoy.yandexmusic.data.network

import android.os.StatFs
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class DownloadProgressInfo(
    val current: Int,
    val total: Int,
    val currentTrackTitle: String = "",
    val currentArtistName: String = "",
    val percent: Float = if (total > 0) current.toFloat() / total else 0f
)

@Singleton
class TrackDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val tracksDir = File(context.filesDir, "tracks").apply {
        if (!exists()) mkdirs()
    }

    private fun fileFor(trackId: String) = File(tracksDir, "$trackId.mp3")

    private val _downloadedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedTrackIds = _downloadedTrackIds.asStateFlow()

    private val _downloadingTrackIds = MutableStateFlow<Set<String>>(emptySet())

    /** The tracks on their way to the device this moment, whoever asked for them. */
    val downloadingTrackIds = _downloadingTrackIds.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow<Long>(0L)
    val cacheSizeBytes = _cacheSizeBytes.asStateFlow()

    private val _downloadProgress = MutableStateFlow<DownloadProgressInfo?>(null)
    val downloadProgress = _downloadProgress.asStateFlow()

    // Before init: declared after it, this empty value would overwrite what init reads from the disk
    @Volatile
    private var savedQualities: Map<String, TrackPreloadManager.StreamQuality> = emptyMap()

    init {
        // Remove leftover temp files from a download the previous process did not finish.
        tracksDir.listFiles()?.filter { it.extension == "tmp" }?.forEach { it.delete() }
        updateCacheStats()
    }

    /** Free bytes where the downloads live, or null when StatFs cannot measure. */
    @Suppress("UsableSpace")
    fun freeBytes(): Long? {
        val target = tracksDir.apply { mkdirs() }
        val stat = runCatching { StatFs(target.path).availableBytes }.getOrDefault(0L)
        return maxOf(stat, target.usableSpace).takeIf { it > 0L }
    }

    private fun updateCacheStats() {
        val all = tracksDir.listFiles().orEmpty()
        val tracks = all.filter { it.extension == "mp3" && it.length() > 0 }
        savedQualities = all.filter { it.extension == "quality" }.mapNotNull { file ->
            runCatching {
                val (codec, kbps) = file.readText().split(':')
                file.nameWithoutExtension to TrackPreloadManager.StreamQuality(codec, kbps.trim().toInt())
            }.getOrNull()
        }.toMap()
        _downloadedTrackIds.value = tracks.map { it.nameWithoutExtension }.toSet()
        _cacheSizeBytes.value = tracks.sumOf { it.length() }
    }

    fun setDownloadProgress(progress: DownloadProgressInfo?) {
        _downloadProgress.value = progress
    }

    /** The downloaded file, or null. Disk access: call off the main thread. */
    fun downloadedFile(trackId: String): File? {
        val file = fileFor(trackId).takeIf { it.length() > 0 }
        // Listed, but gone behind the app's back: the list is read again, so the track plays from the network
        if (file == null && isKnownDownloaded(trackId)) updateCacheStats()
        return file
    }

    /** How much the files of [trackIds] take on the device (disk access: call off the main thread). */
    fun sizeOf(trackIds: Collection<String>): Long = trackIds.distinct().sumOf { fileFor(it).length() }

    fun isTrackDownloaded(trackId: String): Boolean = downloadedFile(trackId) != null

    /** Main-thread friendly check against the in-memory index (no disk access). */
    fun isKnownDownloaded(trackId: String): Boolean = trackId in _downloadedTrackIds.value

    /** Codec and bitrate a downloaded file was saved in; null for files from before 1.6 (the best MP3 then). */
    fun downloadedQuality(trackId: String): TrackPreloadManager.StreamQuality? = savedQualities[trackId]

    /**
     * Saves the track for offline listening. With [replace] an existing copy is swapped for the new one
     * only once the new file is complete (a better quality), so the track stays playable meanwhile.
     * The file keeps the `.mp3` name whatever the codec: the player detects the format from its content.
     */
    suspend fun downloadTrack(
        trackId: String,
        url: String,
        quality: TrackPreloadManager.StreamQuality? = null,
        replace: Boolean = false
    ): Boolean {
        // One download per track: several jobs may want it at once (all liked, the like just given, a playlist,
        // the quality upgrade), and they would write the same temporary file together. The others wait and
        // find the finished file.
        // The locks stay in the map: dropping one while a job is about to take it would let two in again
        return trackLocks.getOrPut(trackId) { Mutex() }.withLock {
            _downloadingTrackIds.update { it + trackId }
            try {
                downloadNow(trackId, url, quality, replace)
            } finally {
                _downloadingTrackIds.update { it - trackId }
            }
        }
    }

    private val trackLocks = ConcurrentHashMap<String, Mutex>()

    private suspend fun downloadNow(
        trackId: String,
        url: String,
        quality: TrackPreloadManager.StreamQuality?,
        replace: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        if (!replace && isTrackDownloaded(trackId)) return@withContext true

        val file = fileFor(trackId)
        val tempFile = File(tracksDir, "$trackId.tmp")

        val encrawKey = if (url.contains("#encraw_key=")) {
            url.substringAfter("#encraw_key=").takeIf { it.isNotBlank() }
        } else null
        val cleanUrl = if (encrawKey != null) url.substringBefore("#encraw_key=") else url

        try {
            val request = Request.Builder().url(cleanUrl).build()
            val isSuccess = okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body
                val expectedLength = body.contentLength()
                var bytesCopied = 0L

                FileOutputStream(tempFile).use { fos ->
                    val rawStream = body.byteStream()
                    val inputStream = if (encrawKey != null) EncrawDecryptor.wrapInputStream(rawStream, encrawKey) else rawStream
                    inputStream.use { bytesCopied = it.copyTo(fos, bufferSize = 16 * 1024) }
                }
                if (expectedLength > 0L && bytesCopied != expectedLength) {
                    Log.w("TrackDownloadManager", "Truncated download for $trackId: expected $expectedLength, got $bytesCopied")
                    return@use false
                }
                true
            }

            if (!isSuccess) {
                tempFile.delete()
                return@withContext false
            }

            // Rename after successful download
            if (file.exists()) file.delete()
            val renamed = tempFile.renameTo(file)
            if (!renamed) {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
            }
            val qualityFile = File(tracksDir, "$trackId.quality")
            if (quality != null) qualityFile.writeText("${quality.codec}:${quality.bitrateKbps}") else qualityFile.delete()
            updateCacheStats()
            return@withContext true
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            Log.w("TrackDownloadManager", "Download failed", e)
            tempFile.delete()
            return@withContext false
        }
    }

    suspend fun removeTrack(trackId: String) = withContext(Dispatchers.IO) {
        File(tracksDir, "$trackId.quality").delete()
        if (fileFor(trackId).delete()) updateCacheStats()
    }

    suspend fun clearMusicCache() = withContext(Dispatchers.IO) {
        tracksDir.listFiles()?.forEach { it.delete() }
        updateCacheStats()
    }
}
