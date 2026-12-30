package com.korenskoy.yandexmusic.presentation.hifi

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One rule for every screen size, instead of a number of its own on each page: the window's size decides how
 * many columns a grid has, how wide a standing page's column is and how big the main element grows. A phone looks
 * as it always did; a tablet or a big head unit gets more columns and bigger elements instead of the phone's sizes
 * with empty space around them. Pure; unit-tested.
 */
object Adaptive {
    private const val WINDOW_SHORT_SIDE_DP = 600f

    /**
     * How much bigger than the app itself its windows (settings, the update, a track's menu) and an artist's or album's
     * page are drawn. Their sizes are a phone's, read from a hand; on a head unit they are read from the driver's seat,
     * so there they are laid out as on a screen [WINDOW_SHORT_SIDE_DP] high whatever its real size.
     */
    fun windowScale(shortSideDp: Float): Float = (shortSideDp / WINDOW_SHORT_SIDE_DP).coerceIn(1f, 1.5f)

    /** The wave's knob: a share of the window's short side, from a small phone's size to a tablet's. */
    fun waveKnob(shortSideDp: Float, landscape: Boolean): Dp =
        (shortSideDp * if (landscape) 0.34f else 0.41f).dp.coerceIn(120.dp, 300.dp)
}
