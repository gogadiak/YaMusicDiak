package com.korenskoy.yandexmusic.presentation

import android.app.Application
import com.korenskoy.yandexmusic.presentation.car.CarWide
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

 

 
}
