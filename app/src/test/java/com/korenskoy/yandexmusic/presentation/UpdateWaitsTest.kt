package com.korenskoy.yandexmusic.presentation

import com.korenskoy.yandexmusic.presentation.update.UpdatePolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The dot on the gear: there while a newer version waits, gone once it is installed or skipped. */
class UpdateWaitsTest {
    @Test
    fun aNewerVersionWaits() = assertTrue(UpdatePolicy.waits(before = false, available = "1.0.6", upToDate = false, skipped = null))

    @Test
    fun aSkippedOneDoesNot() = assertFalse(UpdatePolicy.waits(before = true, available = "1.0.6", upToDate = false, skipped = "1.0.6"))

    @Test
    fun theLatestVersionHasNothingWaiting() = assertFalse(UpdatePolicy.waits(before = true, available = null, upToDate = true, skipped = null))

    @Test
    fun aFailedCheckForgetsNothing() = assertTrue(UpdatePolicy.waits(before = true, available = null, upToDate = false, skipped = null))
}
