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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.data.dto.AlbumDto
import com.korenskoy.yandexmusic.data.dto.ArtistDto
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.HiFiActivityIndicator
import com.korenskoy.yandexmusic.presentation.hifi.hifiAnodized
import com.korenskoy.yandexmusic.presentation.hifi.hifiGlass
import com.korenskoy.yandexmusic.utils.CoverSize
import com.korenskoy.yandexmusic.utils.cover

/**
 * YaMusikDiak: «Поиск» in the car — the only screen of the app. What the search found and what a tap does: a track
 * plays with the other tracks found after it, an artist plays his popular tracks, an album plays from its start.
 */
class CarSearch(
    val query: String,
    val searching: Boolean,
    val tracks: List<TrackDetailsDto>,
    val artists: List<ArtistDto>,
    val albums: List<AlbumDto>,
    val likedTrackIds: Set<String>,
    val onQuery: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onPlayTrack: (TrackDetailsDto, List<TrackDetailsDto>) -> Unit,
    val onPlayArtist: (ArtistDto) -> Unit,
    val onPlayAlbum: (AlbumDto) -> Unit,
    val onToggleLike: (TrackDetailsDto) -> Unit
)

/** The filter over the results: everything, or one kind. */
internal enum class CarSearchFilter { ALL, TRACKS, ARTISTS, ALBUMS }

/** The query is searched from its third letter, as on the old search page. */
internal fun carSearchReady(query: String): Boolean = query.trim().length > 2

/** The round magnifier beside the settings in the car's header. */
@Composable
internal fun CarSearchButton(size: androidx.compose.ui.unit.Dp, open: Boolean, onClick: () -> Unit) {
    val palette = HiFi.palette
    Box(
        Modifier
            .size(size)
            .then(
                if (open) Modifier.hifiAnodized(CircleShape)
                else Modifier.hifiGlass(CircleShape)
            )
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.search_title), onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = stringResource(R.string.search_title),
            tint = if (open) palette.onMetal else palette.textPrimary.copy(alpha = 0.86f),
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/**
 * «Поиск» over the cover's place: the field (the keyboard opens with the panel), the filter, and big rows to tap.
 * The panel stays open after a tap, so the next thing can be found and played without opening it again.
 */
@Composable
internal fun CarSearchPanel(u: Scale, search: CarSearch, modifier: Modifier, onClose: () -> Unit) {
    val palette = HiFi.palette
    var filter by rememberSaveable { mutableStateOf(CarSearchFilter.ALL) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(
        modifier
            .clip(RoundedCornerShape(u(30f)))
            .background(palette.sheetFill.copy(alpha = 0.97f))
            .border(1.dp, palette.glassBorder, RoundedCornerShape(u(30f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(start = u(16f), end = u(16f), top = u(16f), bottom = u(12f))
    ) {
        Row(Modifier.padding(start = u(8f), bottom = u(12f)), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.search_title), color = palette.textPrimary, fontSize = u.sp(28f), lineHeight = u.sp(34f),
                fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(u(56f))
                    .hifiGlass(CircleShape)
                    .clickable(role = Role.Button) { keyboard?.hide(); onClose() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_zakryt), tint = palette.textPrimary, modifier = Modifier.size(u(24f)))
            }
        }
        // The field
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = u(60f))
                .clip(CircleShape)
                .background(palette.pillFill)
                .border(1.dp, palette.glassBorder, CircleShape)
                .padding(start = u(20f), end = u(8f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(u(26f)))
            Spacer(Modifier.width(u(12f)))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (search.query.isEmpty()) {
                    Text(stringResource(R.string.search_treki_artisty_albomy), color = palette.textSecondary, fontSize = u.sp(20f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = search.query,
                    onValueChange = search.onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = palette.textPrimary, fontSize = u.sp(20f)),
                    cursorBrush = SolidColor(palette.textPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); search.onSubmit() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
            if (search.searching) {
                Box(Modifier.size(u(44f)), contentAlignment = Alignment.Center) { HiFiActivityIndicator(size = u(22f)) }
            } else if (search.query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(u(44f))
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { search.onQuery("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_cancel), tint = palette.textSecondary, modifier = Modifier.size(u(22f)))
                }
            }
        }
        Spacer(Modifier.height(u(12f)))
        // The filter
        val chips = listOf(
            CarSearchFilter.ALL to stringResource(R.string.search_filter_all),
            CarSearchFilter.TRACKS to stringResource(R.string.search_filter_tracks),
            CarSearchFilter.ARTISTS to stringResource(R.string.search_filter_artists),
            CarSearchFilter.ALBUMS to stringResource(R.string.search_filter_albums)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(u(8f))) {
            items(chips, key = { it.first.name }) { (kind, label) ->
                val on = kind == filter
                Box(
                    Modifier
                        .heightIn(min = u(48f))
                        .then(if (on) Modifier.hifiAnodized(CircleShape) else Modifier.hifiGlass(CircleShape, fill = palette.pillFill, border = palette.glassBorder))
                        .clickable(role = Role.Tab) { filter = kind }
                        .padding(horizontal = u(20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (on) palette.onMetal else palette.textPrimary, fontSize = u.sp(17f), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(u(8f)))
        val ready = carSearchReady(search.query)
        val showArtists = filter == CarSearchFilter.ALL || filter == CarSearchFilter.ARTISTS
        val showAlbums = filter == CarSearchFilter.ALL || filter == CarSearchFilter.ALBUMS
        val showTracks = filter == CarSearchFilter.ALL || filter == CarSearchFilter.TRACKS
        // «Всё» shows the best few of each kind; a kind of its own shows all that came
        val artists = if (!showArtists) emptyList() else if (filter == CarSearchFilter.ALL) search.artists.take(2) else search.artists
        val albums = if (!showAlbums) emptyList() else if (filter == CarSearchFilter.ALL) search.albums.take(3) else search.albums
        val tracks = if (showTracks) search.tracks else emptyList()
        val nothing = ready && !search.searching && artists.isEmpty() && albums.isEmpty() && tracks.isEmpty()
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(u(4f))) {
            if (nothing) {
                item(key = "nothing") {
                    Text(
                        stringResource(R.string.search_nothing_found), color = palette.textSecondary, fontSize = u.sp(20f), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = u(28f))
                    )
                }
            }
            if (ready) {
                items(artists) { artist ->
                    ResultRow(
                        u, artist.coverUri, CircleShape, Icons.Rounded.Person, artist.name.orEmpty(), stringResource(R.string.search_artist_single),
                        onClick = { keyboard?.hide(); search.onPlayArtist(artist) }
                    ) { PlayKnob(u) }
                }
                items(albums) { album ->
                    ResultRow(
                        u, album.coverUri, RoundedCornerShape(u(12f)), Icons.Rounded.Album, album.title.orEmpty(),
                        listOfNotNull(album.artists.joinToString { it.name.orEmpty() }.ifBlank { null }, album.year?.toString()).joinToString(" · "),
                        onClick = { keyboard?.hide(); search.onPlayAlbum(album) }
                    ) { PlayKnob(u) }
                }
                if (tracks.isNotEmpty() && filter == CarSearchFilter.ALL) {
                    item(key = "tracks_caption") {
                        Text(
                            stringResource(R.string.search_tracks).uppercase(), color = palette.textSecondary, fontSize = u.sp(14f), fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = u(12f), top = u(10f), bottom = u(4f))
                        )
                    }
                }
                items(tracks) { track ->
                    val liked = track.idString in search.likedTrackIds
                    ResultRow(
                        u, track.coverUri, RoundedCornerShape(u(12f)), Icons.AutoMirrored.Rounded.QueueMusic, track.title.orEmpty(),
                        track.artists.joinToString { it.name.orEmpty() },
                        onClick = { keyboard?.hide(); search.onPlayTrack(track, tracks) }
                    ) {
                        Box(
                            Modifier
                                .size(u(56f))
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { search.onToggleLike(track) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.car_source_liked),
                                tint = if (liked) HiFi.Love else palette.textSecondary,
                                modifier = Modifier.size(u(28f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    u: Scale,
    coverUri: String?,
    shape: Shape,
    fallback: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    val palette = HiFi.palette
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = u(76f))
            .clip(RoundedCornerShape(u(20f)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = u(10f), end = u(4f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(u(56f)).clip(shape).background(palette.placeholder), contentAlignment = Alignment.Center) {
            if (coverUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).cover(coverUri, CoverSize.Small).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(fallback, contentDescription = null, tint = palette.textPrimary.copy(alpha = 0.5f), modifier = Modifier.size(u(26f)))
            }
        }
        Spacer(Modifier.width(u(16f)))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = u.sp(21f), lineHeight = u.sp(26f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = palette.textSecondary, fontSize = u.sp(15f), lineHeight = u.sp(20f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(u(8f)))
        trailing()
    }
}

@Composable
private fun PlayKnob(u: Scale) {
    Box(Modifier.size(u(56f)).hifiAnodized(CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HiFi.palette.onMetal, modifier = Modifier.size(u(30f)))
    }
}
