package com.korenskoy.yandexmusic.data.reserve

import android.app.Application
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.network.TrackPreloadManager.StreamQuality
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RoadReserveChaosTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        tempDir = File(app.cacheDir, "reserve_chaos_temp").apply { deleteRecursively(); mkdirs() }
    }

    @Test
    fun aFinishedFileIsTakenInByteForByte() = runBlocking {
        val reserve = RoadReserve(app, OkHttpClient(), json)
        reserve.clear()
        val payload = Random(5).nextBytes(24_576)
        val finished = File(tempDir, "downloaded.tmp").apply { writeBytes(payload) }
        val track = TrackDetailsDto(id = JsonPrimitive("777"), title = "Test Track")

        assertTrue(reserve.adopt(track, finished, StreamQuality("mp3", 320)))

        assertArrayEquals(payload, reserve.fileOf("777")?.readBytes())
        assertFalse("the temporary file is gone", finished.exists())
    }
}
