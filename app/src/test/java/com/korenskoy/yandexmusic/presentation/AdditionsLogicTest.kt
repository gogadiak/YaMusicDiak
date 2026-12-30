package com.korenskoy.yandexmusic.presentation

import android.app.Application
import com.korenskoy.yandexmusic.data.download.OfflineCollection
import com.korenskoy.yandexmusic.data.download.OfflineRules
import com.korenskoy.yandexmusic.data.download.RemoveOutcome
import com.korenskoy.yandexmusic.data.download.TrackOfflineState
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.car.CarWide
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The rules behind 1.14.1's additions: the car on a flat head unit, voice search, one track on the device. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AdditionsLogicTest {

    // --- The car on a flat head unit ---

    @Test
    fun aFlatHeadUnitGetsThreeColumnsAndAUsualOneDoesNot() {
        // 1920×720: the row is 1832 × ~604 units
        val flat = CarWide.layout(width = 1832f, height = 604f)!!
        assertEquals("the cover as tall as the row allows", 600f, flat.cover)
        assertTrue("the player bigger, not too much: ${flat.driverScale}", flat.driverScale > 1f && flat.driverScale <= CarWide.MAX_GROWTH)
        assertTrue("the next tracks readable: ${flat.middle}", flat.middle >= CarWide.MIN_MIDDLE - 0.01f)

        assertNull("16:9 keeps its layout", CarWide.layout(width = 1192f, height = 604f))
        assertNull("2560×1080 (2.37:1) is not wide enough for three columns", CarWide.layout(width = 1618f, height = 604f))
        assertNull("a phone on its side neither", CarWide.layout(width = 1512f, height = 550f))
    }

    @Test
    fun aStatusBarLeavesASmallerCoverAndMoreForTheList() {
        val withBar = CarWide.layout(width = 1832f, height = 556f)!!
        assertEquals(556f, withBar.cover)
        assertTrue(withBar.middle > CarWide.layout(1832f, 604f)!!.middle)
    }

 

    // --- One track on the device ---

    private fun track(id: String) = TrackDetailsDto(id = JsonPrimitive(id), title = "Трек $id")

    @Test
    fun aTrackDownloadedByItselfIsKeptAndShown() {
        val singles = OfflineCollection(OfflineCollection.SINGLES_KEY, "Отдельные треки", tracks = listOf(track("5")))
        assertTrue(singles.isSingles)
        assertEquals(TrackOfflineState.DOWNLOADING, OfflineRules.trackState("5", onDevice = emptySet(), singles = singles))
        assertEquals(TrackOfflineState.DONE, OfflineRules.trackState("5", onDevice = setOf("5"), singles = singles))
        assertEquals(TrackOfflineState.NONE, OfflineRules.trackState("6", onDevice = emptySet(), singles = singles))
        assertEquals("downloaded with the liked ones: on the device too", TrackOfflineState.DONE, OfflineRules.trackState("6", setOf("6"), null))
        // Unliked, it stays: the set keeps it, as a kept playlist would
        assertTrue("5" in OfflineRules.kept(listOf(singles), liked = emptySet()))
        // And "Скачанные" lists it
        assertEquals(listOf("5"), OfflineRules.downloadedTracks(emptyList(), listOf(singles), setOf("5")).map { it.idString })
    }

    @Test
    fun takingATrackOffTheDeviceSaysWhyItStays() {
        assertEquals(RemoveOutcome.REMOVED, OfflineRules.removeOutcome(inKeptCollection = false, liked = true, autoDownloadLiked = false))
        assertEquals(RemoveOutcome.KEPT_BY_COLLECTION, OfflineRules.removeOutcome(inKeptCollection = true, liked = false, autoDownloadLiked = false))
        assertEquals("it would only come back", RemoveOutcome.KEPT_BY_AUTO_DOWNLOAD, OfflineRules.removeOutcome(inKeptCollection = false, liked = true, autoDownloadLiked = true))
        assertEquals(RemoveOutcome.REMOVED, OfflineRules.removeOutcome(inKeptCollection = false, liked = false, autoDownloadLiked = true))
    }
}
