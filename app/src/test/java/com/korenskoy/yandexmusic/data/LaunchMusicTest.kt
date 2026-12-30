package com.korenskoy.yandexmusic.data

import com.korenskoy.yandexmusic.data.player.LaunchMusic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** «Музыка при запуске» plays for every opening of the app, not once per process. */
class LaunchMusicTest {

    @Test
    fun theMusicOnLaunchPlaysForEveryOpening() {
        val music = LaunchMusic()
        assertTrue(music.claim(launch = 1))
        // The same opening (the screen came back, the activity recreated): not again
        assertFalse(music.claim(launch = 1))
        // Opened again after Back with the process alive (a head unit after its sleep): again
        assertTrue(music.claim(launch = 2))
        assertFalse(music.claim(launch = 2))
    }
}
