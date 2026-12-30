package com.korenskoy.yandexmusic.presentation

import com.korenskoy.yandexmusic.presentation.hifi.Adaptive
import org.junit.Assert.assertEquals
import org.junit.Test

/** One sizing rule for phones, tablets and head units: a tablet gets more and bigger, not a phone's sizes in space. */
class AdaptiveTest {

    @Test
    fun aWindowIsAPhonesOnAPhoneAndIsReadFromTheDriversSeatInACar() {
        assertEquals("a phone", 1f, Adaptive.windowScale(412f), 0.01f)
        assertEquals("an old low head unit", 1f, Adaptive.windowScale(600f), 0.01f)
        assertEquals("the Leopard 5: 2560×1440 at 320 dpi", 1.2f, Adaptive.windowScale(720f), 0.01f)
        assertEquals("the same screen at 240 dpi: as big to the eye", 1.5f, Adaptive.windowScale(960f), 0.01f)
    }

    @Test
    fun theWaveKnobGrowsWithTheScreen() {
        assertEquals(168.92f, Adaptive.waveKnob(412f, landscape = false).value, 0.01f)
        assertEquals(300f, Adaptive.waveKnob(800f, landscape = false).value, 0.01f)
        assertEquals(120f, Adaptive.waveKnob(250f, landscape = true).value, 0.01f)
    }
}
