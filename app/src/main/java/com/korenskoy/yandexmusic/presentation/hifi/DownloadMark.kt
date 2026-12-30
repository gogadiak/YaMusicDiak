package com.korenskoy.yandexmusic.presentation.hifi

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.korenskoy.yandexmusic.R

/** Where a track's file is. */
enum class OnDevice { NO, COMING, YES }

/** A track's file, in every list: a mark once it is on the device, a small ring while it is on its way, else nothing. */
@Composable
fun DownloadMark(onDevice: OnDevice, size: Dp, modifier: Modifier = Modifier) {
    val palette = HiFi.palette
    when (onDevice) {
        OnDevice.NO -> Unit
        OnDevice.YES -> Icon(
            Icons.Rounded.DownloadDone,
            contentDescription = stringResource(R.string.cd_skachan),
            tint = palette.textSecondary,
            modifier = modifier.size(size)
        )
        OnDevice.COMING -> {
            val coming = stringResource(R.string.cd_skachivaetsya)
            HiFiActivityIndicator(
                size = size,
                color = palette.textPrimary.copy(alpha = 0.8f),
                modifier = modifier.semantics { contentDescription = coming }
            )
        }
    }
}
