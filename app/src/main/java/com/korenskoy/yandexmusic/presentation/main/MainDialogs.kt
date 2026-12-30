package com.korenskoy.yandexmusic.presentation.main

import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.updater.UpdateCheckResult
import com.korenskoy.yandexmusic.presentation.catalog.CatalogViewModel
import com.korenskoy.yandexmusic.presentation.crash.CrashLogDialog
import com.korenskoy.yandexmusic.presentation.crash.CrashLogViewModel
import com.korenskoy.yandexmusic.presentation.main.components.TrackContextMenu
import com.korenskoy.yandexmusic.presentation.update.UpdateDialog
import com.korenskoy.yandexmusic.presentation.update.UpdateViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

/** "⋮" on any track. */
@Composable
internal fun TrackMenuHost(
    track: TrackDetailsDto,
    viewModel: MainViewModel,
    catalogVm: CatalogViewModel,
    likedTrackIds: Set<String>,
    snackbar: SnackbarHostState,
    onDismiss: () -> Unit,
    onShare: (TrackDetailsDto) -> Unit
) {
    val playNextDone = stringResource(R.string.track_menu_play_next_done)
    val scope = rememberCoroutineScope()
    TrackContextMenu(
        track = track,
        isLiked = track.idString in likedTrackIds,
        onDismiss = onDismiss,
        onPlayNext = {
            viewModel.enqueueNext(track)
            scope.launch { snackbar.showSnackbar(playNextDone) }
        },
        onToggleLike = { viewModel.toggleLike(track) },
        onTrackWave = { viewModel.startTrackWave(track) },
        onShare = { onShare(track) },
        onOpenArtist = track.artists.firstNotNullOfOrNull { artist -> artist.idString?.let { id -> id to artist.name.orEmpty() } }
            ?.let { (id, name) -> { catalogVm.openArtist(id, name) } },
        onOpenAlbum = track.albums.firstOrNull()?.let { album ->
            val albumId = (album.id as? JsonPrimitive)?.content ?: return@let null
            { catalogVm.openAlbum(albumId, album.title.orEmpty()) }
        }
    )
}

/** The in-app update offer, while one is available. */
@Composable
internal fun UpdateHost(updateVm: UpdateViewModel) {
    val result by updateVm.checkResult.collectAsStateWithLifecycle()
    val progress by updateVm.downloadProgress.collectAsStateWithLifecycle()
    val status by updateVm.statusMessage.collectAsStateWithLifecycle()
    val mismatch by updateVm.isSignatureMismatch.collectAsStateWithLifecycle()
    val install by updateVm.installState.collectAsStateWithLifecycle()
    val hasInstallPermission by updateVm.hasInstallPermission.collectAsStateWithLifecycle()
    val permissionSettingsFailed by updateVm.permissionSettingsFailed.collectAsStateWithLifecycle()
    // Back from the system's "install?" window: the clock for a hung install starts
    LifecycleResumeEffect(Unit) {
        updateVm.onAppResumed()
        onPauseOrDispose { }
    }
    val update = result as? UpdateCheckResult.UpdateAvailable ?: return
    UpdateDialog(
        updateInfo = update,
        downloadProgress = progress,
        statusMessage = status,
        hasInstallPermission = hasInstallPermission,
        isSignatureMismatch = mismatch,
        onRequestPermission = { updateVm.openInstallPermissionSettings() },
        onStartDownload = { updateVm.startDownload(update.apkDownloadUrl) },
        onInstall = { updateVm.installDownloaded(forceSystemInstall = true) },
        onShareOrSave = { updateVm.shareOrSaveDownloadedApk() },
        onDismiss = { updateVm.dismiss() },
        onSkip = { updateVm.skip() },
        installState = install,
        failedBefore = updateVm.failedBefore(update.versionName),
        onRetry = { updateVm.retryInstall() },
        onSaveFile = { updateVm.saveDownloadedApk() },
        permissionSettingsFailed = permissionSettingsFailed,
        onCopyLink = { updateVm.copyDownloadLink() }
    )
}

/** Account management (from Settings) and the profile picker shown at start when there are several accounts. */
@Composable
internal fun CrashLogHost(crashVm: CrashLogViewModel, onDismiss: () -> Unit) {
    val reports by crashVm.reports.collectAsStateWithLifecycle()
    CrashLogDialog(reports = reports, onSend = { crashVm.send() }, onClear = { crashVm.clear() }, onDismiss = onDismiss)
}
