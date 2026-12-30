package com.korenskoy.yandexmusic.presentation.car

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.OnDevice
import com.korenskoy.yandexmusic.presentation.hifi.hifiAnodized
import com.korenskoy.yandexmusic.presentation.hifi.hifiGlass
import com.korenskoy.yandexmusic.utils.russianQuantityString

/* DiakMusic: «Список» — the whole list that plays («Любимое», «Скачанные», «Хиты», an album…), not only what is next. */

/** Where the list opens: a little above the playing track, so the one before it is in sight too. Pure; unit-tested. */
fun carListStartIndex(tracks: List<TrackDetailsDto>, currentId: String?): Int {
    val i = if (currentId == null) -1 else tracks.indexOfFirst { it.idString == currentId }
    return (i - 1).coerceAtLeast(0)
}

/** «Очередь · 24 трека»; with a whole list one button «Очередь · Список ›» — both are tabs of one panel. */
@Composable
internal fun QueuePills(u: Scale, count: String, onQueue: () -> Unit, withList: Boolean) {
    if (withList) QueueListPill(u, onClick = onQueue) else QueuePill(u, count, onClick = onQueue)
}

/** The one button under the cover for the queue and the whole list. */
@Composable
internal fun QueueListPill(u: Scale, onClick: () -> Unit) {
    val palette = HiFi.palette
    val description = stringResource(R.string.car_queue_and_list)
    Row(
        Modifier
            .height(u(64f))
            .hifiGlass(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = u(28f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(u(24f)))
        Spacer(Modifier.width(u(12f)))
        Text(stringResource(R.string.car_queue), color = palette.textPrimary, fontSize = u.sp(20f), fontWeight = FontWeight.Bold, maxLines = 1)
        Text(" · " + stringResource(R.string.car_list) + " ›", color = palette.textSecondary, fontSize = u.sp(20f), fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** «Очередь · 8» | «Весь список · 120»: two tabs in the panel's header, the chosen one in metal. */
@Composable
internal fun CarPanelTabs(
    u: Scale,
    listSelected: Boolean,
    queueCount: Int,
    listCount: Int,
    onQueue: () -> Unit,
    onList: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(u(8f)), verticalAlignment = Alignment.CenterVertically) {
        // The queue's tab is short and keeps its width; the list's takes the rest (500 wide: both whole)
        CarTab(u, stringResource(R.string.car_queue) + " · " + queueCount, selected = !listSelected, onClick = onQueue, modifier = Modifier)
        CarTab(u, stringResource(R.string.car_list_all) + " · " + listCount, selected = listSelected, onClick = onList, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun CarTab(u: Scale, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val palette = HiFi.palette
    Box(
        modifier
            .height(u(56f))
            .then(if (selected) Modifier.hifiAnodized(CircleShape) else Modifier.hifiGlass(CircleShape, fill = palette.pillFill, border = palette.glassBorder))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = u(18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) palette.onMetal else palette.textSecondary,
            fontSize = u.sp(18f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** «СПИСОК ›» in a caption row (the «Далее» row, the next tracks on a flat head unit). */
@Composable
internal fun ListCaption(u: Scale, fontSize: TextUnit, onClick: () -> Unit) {
    val description = stringResource(R.string.car_list_all)
    Text(
        stringResource(R.string.car_list).uppercase() + " ›",
        color = HiFi.palette.textSecondary,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.16.em,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(u(8f)))
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = u(6f), vertical = u(4f))
    )
}

/** The whole list over the cover's place: from its start, the playing track marked and in sight; a tap plays that track. */
@Composable
internal fun CarListPanel(
    u: Scale,
    modifier: Modifier,
    title: String,
    tracks: List<TrackDetailsDto>,
    current: TrackDetailsDto?,
    onClick: (TrackDetailsDto) -> Unit,
    onClose: () -> Unit,
    /** DiakMusic: «Очередь | Весь список» in place of the title; null — the title. */
    tabs: (@Composable RowScope.() -> Unit)? = null,
    /** «Любимое»: which of the tracks are on the device; null — another list. */
    downloads: CarDownloads? = null
) {
    val palette = HiFi.palette
    val currentId = current?.idString
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = remember(tracks) { carListStartIndex(tracks, currentId) })
    Column(
        modifier
            .clip(RoundedCornerShape(u(30f)))
            .background(palette.sheetFill.copy(alpha = 0.97f))
            .border(1.dp, palette.glassBorder, RoundedCornerShape(u(30f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(start = u(16f), end = u(16f), top = u(18f), bottom = u(8f))
    ) {
        Row(Modifier.padding(start = u(8f), end = u(2f), bottom = u(8f)), verticalAlignment = Alignment.CenterVertically) {
            if (tabs != null) {
                tabs()
                Spacer(Modifier.width(u(12f)))
            } else Column(Modifier.weight(1f)) {
                Text(title, color = palette.textPrimary, fontSize = u.sp(28f), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    russianQuantityString(tracks.size, R.string.tracks_count_one, R.string.tracks_count_few, R.string.tracks_count_many),
                    color = palette.textSecondary, fontSize = u.sp(15f), maxLines = 1
                )
            }
            Box(
                Modifier
                    .size(u(56f))
                    .hifiGlass(CircleShape)
                    .clickable(role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_zakryt), tint = palette.textPrimary, modifier = Modifier.size(u(24f)))
            }
        }
        if (downloads != null) DownloadsLine(u, downloads, tracks)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(u(4f))
        ) {
            items(tracks.size, key = { "l" + it + tracks[it].idString }) { index ->
                val track = tracks[index]
                val isCurrent = track.idString == currentId
                QueueRow(u, track, isCurrent = isCurrent, onDevice = downloads?.of(track) ?: OnDevice.NO, onClick = if (isCurrent) null else ({ onClick(track) }))
            }
        }
    }
}
