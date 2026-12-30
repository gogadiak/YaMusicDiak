package com.korenskoy.yandexmusic.presentation.car

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.HiFiWellButton

/** The gear; with a dot while a newer version waits to be installed. */
@Composable
internal fun CarSettingsButton(size: Dp, updateWaits: Boolean, onClick: () -> Unit) {
    val palette = HiFi.palette
    Box {
        HiFiWellButton(
            onClick = onClick,
            contentDescription = stringResource(if (updateWaits) R.string.car_settings_update_cd else R.string.library_settings),
            size = size
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.textPrimary.copy(alpha = 0.86f), modifier = Modifier.size(size * 0.46f))
        }
        if (updateWaits) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(size * 0.27f)
                    .background(palette.love, CircleShape)
                    .border(2.dp, palette.ground, CircleShape)
            )
        }
    }
}
