package com.korenskoy.yandexmusic.data.download

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.korenskoy.yandexmusic.data.player.PlaybackWorld
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.awaitState
import com.korenskoy.yandexmusic.data.player.PlaybackWorld.Companion.onMain
import kotlinx.coroutines.runBlocking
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

    @Test
    fun aLikeAsksForTheFileAndTakenBackRemovesIt() = runBlocking {
        WorkManager.initialize(world.context, Configuration.Builder().build())
        val heart = world.startApp().let { app -> onMain { world.heartOf(app) } }
        val track = world.track("7")

        onMain { heart.toggleLike(track) }
        WorkManager.getInstance(world.context).getWorkInfosForUniqueWorkFlow("download_track_7").awaitState { it.isNotEmpty() }

        world.putOnDevice("7")
        onMain { heart.toggleLike(track) }
        world.awaitGone("7")
    }
}
