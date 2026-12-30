package com.korenskoy.yandexmusic.presentation.player

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.HiFiMotion
import com.korenskoy.yandexmusic.presentation.hifi.TimelineMath



/** "1:22 … −3:24": recomposes once a second (or with the finger), not with every progress tick. */
@Composable
internal fun TimeReadout(
    progress: () -> Long,
    durationMs: Long,
    scrub: Float?,
    fontSize: TextUnit = 13.sp,
    lineHeight: TextUnit = 16.sp,
    lift: Dp = 4.dp
) {
    val palette = HiFi.palette
    val currentProgress by rememberUpdatedState(progress)
    val second by remember(durationMs, scrub) {
        derivedStateOf { (scrub?.let { TimelineMath.seekPosition(it, durationMs) } ?: currentProgress()) / 1000L }
    }
    val (elapsed, remaining) = TimelineMath.readout(second * 1000L, durationMs)
    val color by animateColorAsState(
        if (scrub != null) palette.textPrimary.copy(alpha = 0.95f) else palette.textSecondary,
        HiFiMotion.quick(),
        label = "time_color"
    )
    Row(Modifier.fillMaxWidth().offset(y = -lift), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(elapsed, color = color, fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
        Text(remaining, color = color, fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

