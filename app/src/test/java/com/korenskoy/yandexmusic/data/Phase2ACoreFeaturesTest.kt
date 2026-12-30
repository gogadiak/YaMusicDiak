package com.korenskoy.yandexmusic.data

import android.app.Application
import com.korenskoy.yandexmusic.data.cache.PlaybackSnapshot
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.updater.GitHubUpdateManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class Phase2ACoreFeaturesTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun playbackSnapshotSerializesShuffledAndIsBackwardCompatible() {
        val snapshot = PlaybackSnapshot(
            userFolder = "u1",
            source = "LIBRARY",
            queue = listOf(TrackDetailsDto(id = JsonPrimitive("10"), title = "A")),
            currentTrackId = "10",
            positionMs = 42_000L,
            shuffled = true
        )
        val encoded = json.encodeToString(PlaybackSnapshot.serializer(), snapshot)
        val decoded = json.decodeFromString(PlaybackSnapshot.serializer(), encoded)
        assertTrue(decoded.shuffled)
        assertEquals(42_000L, decoded.positionMs)

        // Legacy 1.16.2 snapshot JSON without "shuffled" field must still decode with false default.
        val legacyJson = """{"userFolder":"u1","source":"LIBRARY","queue":[],"currentTrackId":"10","positionMs":5000}"""
        val decodedLegacy = json.decodeFromString(PlaybackSnapshot.serializer(), legacyJson)
        assertFalse(decodedLegacy.shuffled)
    }

    @Test
    fun updaterOpenSettingsReturnsFalseWithoutCrashingWhenNoActivityResolves() {
        val app = RuntimeEnvironment.getApplication()
        val manager = GitHubUpdateManager(app, OkHttpClient())
        // Robolectric packageManager has no system Settings activities registered by default: must safely return false.
        assertFalse(manager.openInstallPermissionSettings())
    }
}
