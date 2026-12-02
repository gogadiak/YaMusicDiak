package com.korenskoy.yandexmusic.presentation.car

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.List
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.hifiGlass
import com.korenskoy.yandexmusic.utils.russianQuantityString

/* YaMusikDiak: «Список» — the whole list that plays («Любимое», «Скачанные», «Хиты», an album…), not only what is next. */

/** Standing, the room (in the car's units) for «Очередь» and «Список» both with their words; less — «Список» is an icon. */
internal const val LIST_LABEL_ROOM = 520f

/** Where the list opens: a little above the playing track, so the one before it is in sight too. Pure; unit-tested. */
fun carListStartIndex(tracks: List<TrackDetailsDto>, currentId: String?): Int {
    val i = if (currentId == null) -1 else tracks.indexOfFirst { it.idString == currentId }
    return (i - 1).coerceAtLeast(0)
}

/** «Очередь · 24 трека» and, when there is a whole list, «Список» beside it. */
@Composable
internal fun QueuePills(u: Scale, count: String, onQueue: () -> Unit, onList: (() -> Unit)?, labeled: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(u(12f)), verticalAlignment = Alignment.CenterVertically) {
        QueuePill(u, count, onClick = onQueue)
        if (onList != null) ListPill(u, labeled = labeled, height = u(64f), onClick = onList)
    }
}

/** The glass «Список» button: an icon with the word, or the icon alone in a circle. */
@Composable
internal fun ListPill(u: Scale, labeled: Boolean, height: Dp, onClick: () -> Unit) {
    val palette = HiFi.palette
    val description = stringResource(R.string.car_list_all)
    Row(
        Modifier
            .height(height)
            .then(if (labeled) Modifier else Modifier.width(height))
            .hifiGlass(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = if (labeled) u(24f) else 0.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(u(24f)))
        if (labeled) {
            Spacer(Modifier.width(u(10f)))
            Text(stringResource(R.string.car_list), color = palette.textPrimary, fontSize = u.sp(20f), fontWeight = FontWeight.Bold, maxLines = 1)
        }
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
    onClose: () -> Unit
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
            Column(Modifier.weight(1f)) {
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
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(u(4f))
        ) {
            items(tracks.size, key = { "l" + it + tracks[it].idString }) { index ->
                val track = tracks[index]
                val isCurrent = track.idString == currentId
                QueueRow(u, track, isCurrent = isCurrent, onClick = if (isCurrent) null else ({ onClick(track) }))
            }
        }
    }
}
