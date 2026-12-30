package com.korenskoy.yandexmusic.utils

import org.junit.Assert.assertEquals
import org.junit.Test

/** Beside a navigator or in a launcher’s strip the app has less room than the screen. */
class ScaleInAWindowTest {

    @Test
    fun inAWindowAutoIsLimitedButTheScreenStillDecidesIt() {
        // A dense unit scaled up to 140 % by "Авто": a strip of 300 px holds no more than 100 %
        val screen = DisplayScaleInfo(1280, 720, 160, 224, autoScale = 1.4f, reason = AutoScaleReason.SCALED)
        val strip = DisplayScale.inWindow(screen, 1280, 300)
        assertEquals(1.0f, strip.autoScale, 0.001f)
        assertEquals(AutoScaleReason.LIMITED, strip.reason)
        // Unknown window (before the first layout): the screen's own answer
        assertEquals(screen, DisplayScale.inWindow(screen, 0, 0))
        // Whole screen: as before
        assertEquals(1.4f, DisplayScale.inWindow(screen, 1280, 720).autoScale, 0.001f)
    }
}
