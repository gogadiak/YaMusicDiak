package com.korenskoy.yandexmusic.data.player

import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/** «Музыка при запуске» plays once per opening of the app, not once per process and not on every return to it. */
@Singleton
class LaunchMusic @Inject constructor() {
    private val claimed = AtomicLong(NO_LAUNCH)

    /**
     * True only the first time for this [launch] (the app opened afresh, see MainActivity). Once per process before:
     * opened again after Back while the process lived on (a head unit after its sleep, the music's service), the app
     * did not start the music — a force stop "helped".
     */
    fun claim(launch: Long): Boolean = claimed.getAndSet(launch) != launch

    private companion object {
        const val NO_LAUNCH = Long.MIN_VALUE
    }
}
