package com.korenskoy.yandexmusic.data.download

import android.app.Application
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.korenskoy.yandexmusic.data.player.PlaybackWorld
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.awaitState
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** 1.0.4 (owner): a like brings the track onto the device by itself, taking the like back takes it off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class LikeAndDownloadTest {
    private val world = PlaybackWorld()

    @Before
    fun setUp() = WorkManagerTestInitHelper.initializeTestWorkManager(world.context)

    @Test
    fun aLikeAsksForTheFileAndTakenBackRemovesIt() = runBlocking {
        val heart = world.startApp().let { app -> onMain { world.heartOf(app) } }
        val track = world.track("7")

        onMain { heart.toggleLike(track) }
        WorkManager.getInstance(world.context).getWorkInfosForUniqueWorkFlow("download_track_7").awaitState { it.isNotEmpty() }

        world.putOnDevice("7")
        onMain { heart.toggleLike(track) }
        world.awaitGone("7")
    }

    /** Downloaded by hand, then liked: without the like it is gone from «Скачанные» all the same. */
    @Test
    fun aTrackDownloadedByHandLeavesWithItsLike() = runBlocking {
        val track = world.track("7")
        world.cache.saveLikedTracks(world.userFolder, listOf(track))
        world.collections.save(OfflineCollection(OfflineCollection.SINGLES_KEY, "Треки", tracks = listOf(track)))
        world.putOnDevice("7")
        val heart = world.startApp().let { app -> onMain { world.heartOf(app) } }

        onMain { heart.toggleLike(track) }

        world.awaitGone("7")
        assertEquals(emptyList<String>(), world.offline.downloadedNow().map { it.idString })
    }

    @Test
    fun aLikeTakenBackOnThePhoneTakesTheFileOffTheCar() = runBlocking {
        world.cache.saveLikedTracks(world.userFolder, listOf(world.track("stays"), world.track("goes")))
        listOf("stays", "goes").forEach(world::putOnDevice)
        val app = world.startApp()

        world.syncLikes(app, onServer = listOf("stays"))
        assertEquals(listOf(true, false), listOf("stays", "goes").map(world::isOnDevice))

        world.syncLikes(app, onServer = emptyList())
        assertEquals("an empty answer wipes nothing", true, world.isOnDevice("stays"))
    }

    /** The file may land after the like is gone: what lands is looked at once more. */
    @Test
    fun onlyWhatNothingKeepsLeavesTheDevice() = runBlocking {
        world.cache.saveLikedTracks(world.userFolder, listOf(world.track("liked")))
        world.collections.save(OfflineCollection(OfflineCollection.albumKey("7"), "Альбом", tracks = listOf(world.track("album"))))
        listOf("liked", "album", "late").forEach(world::putOnDevice)
        world.startApp()

        world.offline.deleteUnkept(listOf("liked", "album", "late"))

        assertEquals(listOf(true, true, false), listOf("liked", "album", "late").map(world::isOnDevice))
    }
}
