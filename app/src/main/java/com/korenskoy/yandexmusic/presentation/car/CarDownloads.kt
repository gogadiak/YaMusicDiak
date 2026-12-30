package com.korenskoy.yandexmusic.presentation.car

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.data.download.DownloadQueueState
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.OnDevice
import com.korenskoy.yandexmusic.presentation.hifi.hifiAnodized
import com.korenskoy.yandexmusic.presentation.hifi.hifiGlass

/** «Любимое» on the device: what its whole list shows beside the tracks, and «Скачать всё» for the likes of before. */
@Immutable
class CarDownloads(
    private val onDevice: Set<String> = emptySet(),
    private val coming: Set<String> = emptySet(),
    val all: DownloadQueueState = DownloadQueueState.IDLE,
    val onDownloadAll: () -> Unit = {},
    val onStop: () -> Unit = {}
) {
    fun of(track: TrackDetailsDto): OnDevice = when (track.idString) {
        in onDevice -> OnDevice.YES
        in coming -> OnDevice.COMING
        else -> OnDevice.NO
    }
}

/** «Скачано 120 из 340», and beside it «Скачать всё» — or «Остановить» while that goes on; no button once all is here. */
@Composable
internal fun DownloadsLine(u: Scale, downloads: CarDownloads, tracks: List<TrackDetailsDto>) {
    val palette = HiFi.palette
    val here = tracks.count { downloads.of(it) == OnDevice.YES }
    val count = stringResource(R.string.download_progress_count, here, tracks.size)
    Row(Modifier.fillMaxWidth().padding(start = u(8f), end = u(2f), top = u(6f), bottom = u(10f)), verticalAlignment = Alignment.CenterVertically) {
        Text(
            when {
                here == tracks.size -> stringResource(R.string.download_all_nothing)
                downloads.all == DownloadQueueState.WAITING -> stringResource(R.string.car_downloads_waiting, count)
                else -> count
            },
            color = palette.textSecondary, fontSize = u.sp(17f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        when {
            here == tracks.size -> Unit
            downloads.all == DownloadQueueState.IDLE -> DownloadsButton(u, stringResource(R.string.car_downloads_all), metal = true, downloads.onDownloadAll)
            else -> DownloadsButton(u, stringResource(R.string.car_downloads_stop), metal = false, downloads.onStop)
        }
    }
}

@Composable
private fun DownloadsButton(u: Scale, label: String, metal: Boolean, onClick: () -> Unit) {
    val palette = HiFi.palette
    Spacer(Modifier.width(u(12f)))
    Box(
        Modifier
            .height(u(56f))
            .then(if (metal) Modifier.hifiAnodized(CircleShape) else Modifier.hifiGlass(CircleShape, fill = palette.pillFill, border = palette.glassBorder))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = u(22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (metal) palette.onMetal else palette.textPrimary, fontSize = u.sp(18f), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
