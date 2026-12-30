package com.korenskoy.yandexmusic.presentation.main.components

import com.korenskoy.yandexmusic.presentation.hifi.showsExplicit
import com.korenskoy.yandexmusic.presentation.hifi.TrackTitleLine
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import com.korenskoy.yandexmusic.utils.currentWindowSizeDp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import com.korenskoy.yandexmusic.presentation.hifi.AppDialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.korenskoy.yandexmusic.presentation.hifi.rememberAiMark
import com.korenskoy.yandexmusic.presentation.hifi.AiChip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.graphics.vector.ImageVector
import com.korenskoy.yandexmusic.presentation.hifi.AppScale
import com.korenskoy.yandexmusic.presentation.hifi.windowDensity
import com.korenskoy.yandexmusic.presentation.hifi.HiFiDialogDefaults
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.activity.compose.BackHandler
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto

/** Opens the track menu. MainScreen provides it, so every [TrackItem] shows the "⋮" button. */
fun interface TrackMenuLauncher {
    fun open(track: TrackDetailsDto)
}

val LocalTrackMenu = staticCompositionLocalOf<TrackMenuLauncher?> { null }

/** What can be done with a track: play it next, start its wave, open its artist or album, like it, share it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackContextMenu(
    track: TrackDetailsDto,
    isLiked: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenArtist: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
    onTrackWave: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Back is handled below: the sheet's own would hide it without telling the caller first
    val density = windowDensity()
    // A low screen on its side (a flat head unit): a panel at the side, the whole height of it, so every item
    // can be reached; anywhere else the sheet from the bottom. Both scroll when the items do not fit
    val window = currentWindowSizeDp()
    val asSidePanel = com.korenskoy.yandexmusic.utils.isLandscapeWindow() && window.heightDp < SIDE_PANEL_BELOW_DP
    val menuScroll = rememberScrollState()
    val close: () -> Unit = {
        if (asSidePanel) onDismiss() else scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    val palette = HiFi.palette
    val containerColor = HiFiDialogDefaults.containerColor()
    val menuBody: @Composable () -> Unit = {
        BackHandler { close() }
        Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(menuScroll)
                .padding(bottom = if (asSidePanel) 12.dp else 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 24.dp, end = if (asSidePanel) 12.dp else 24.dp, top = 4.dp)) {
                TrackTitleLine(
                    title = track.title ?: stringResource(R.string.bez_nazvaniya),
                    explicit = track.showsExplicit,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (asSidePanel) {
                    // No swipe to close a side panel: a button does it
                    val closeLabel = stringResource(R.string.cd_zakryt)
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.pillFill)
                            .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = closeLabel, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Text(
                text = track.artists.joinToString { it.name.orEmpty() },
                color = palette.textSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            // What Yandex says about AI in this track, word for word
            val aiMark = rememberAiMark(track)
            if (aiMark != null) {
                Row(
                    Modifier
                        .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.pillFill)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AiChip(fontSize = 11.sp, height = 22.dp, horizontal = 7.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(aiMark, color = palette.textPrimary.copy(alpha = 0.86f), fontSize = 14.sp, lineHeight = 19.sp)
                        Text(stringResource(R.string.ai_menu_source), color = palette.textTertiary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }

            if (onTrackWave != null && !track.isRadio) {
                ContextMenuItem(Icons.Rounded.Waves, stringResource(R.string.wave_by_track)) {
                    onTrackWave()
                    onDismiss()
                }
            }
            ContextMenuItem(Icons.Default.SkipNext, stringResource(R.string.track_context_menu_igrat_sleduyuschim)) {
                onPlayNext()
                onDismiss()
            }
            if (onOpenArtist != null) {
                ContextMenuItem(Icons.Default.Person, stringResource(R.string.track_menu_artist, (track.artists.firstOrNull { it.idString != null } ?: track.artists.firstOrNull())?.name.orEmpty())) {
                    onOpenArtist()
                    onDismiss()
                }
            }
            if (onOpenAlbum != null) {
                ContextMenuItem(Icons.Default.Album, stringResource(R.string.track_menu_album, track.albums.firstOrNull()?.title.orEmpty()).removeSuffix(": ")) {
                    onOpenAlbum()
                    onDismiss()
                }
            }
            ContextMenuItem(
                if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                stringResource(if (isLiked) R.string.track_menu_unlike else R.string.track_menu_like),
                iconTint = if (isLiked) palette.love else palette.textPrimary.copy(alpha = 0.75f)
            ) {
                onToggleLike()
                onDismiss()
            }
            if (onShare != null && !track.isRadio) {
                ContextMenuItem(Icons.Rounded.Share, stringResource(R.string.share_track_title)) {
                    onShare()
                    onDismiss()
                }
            }
        }
        // More below: a soft fade says so
        if (menuScroll.canScrollForward) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, containerColor)))
            )
        }
        }
    }
    if (asSidePanel) {
        AppDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnBackPress = false)
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                )
                val panelMax = if (window.widthDp < 480) (window.widthDp * 0.72f).dp else SIDE_PANEL_MAX
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(sidePanelWidth(window.widthDp.dp).coerceAtMost(panelMax))
                        .fillMaxHeight()
                        // Clear of every system bar on any side and of a camera cutout
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(containerColor)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                        .padding(top = 14.dp)
                ) { menuBody() }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = containerColor,
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false)
        ) {
            com.korenskoy.yandexmusic.presentation.hifi.SyncDialogWindowSystemBars()
            AppScale(density) {
                Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                    menuBody()
                }
            }
        }
    }
}

/** Lower than this on its side, the track menu is a panel at the side instead of a sheet. */
private const val SIDE_PANEL_BELOW_DP = 600
private val SIDE_PANEL_MAX = 420.dp

@Composable
private fun ContextMenuItem(
    icon: ImageVector,
    text: String,
    iconTint: Color = HiFi.palette.textPrimary.copy(alpha = 0.75f),
    onClick: () -> Unit
) {
    val palette = HiFi.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            fontSize = 16.sp,
            color = palette.textPrimary
        )
    }
}
