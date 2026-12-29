package com.korenskoy.yandexmusic.presentation

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.korenskoy.yandexmusic.presentation.main.components.SettingsActions
import com.korenskoy.yandexmusic.presentation.main.components.SettingsSheet
import com.korenskoy.yandexmusic.presentation.main.components.SettingsUiState
import com.korenskoy.yandexmusic.ui.theme.YandexMusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.0.4 (owner): the app is updated from its menu — one tap after the gear, lying and standing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class SettingsUpdateTest {
    @get:Rule
    val compose = createComposeRule()

    private fun theFirstPageChecks() {
        var asked = 0
        compose.setContent {
            YandexMusicTheme {
                SettingsSheet(state = SettingsUiState(updateStatus = "Установлена последняя версия"), actions = SettingsActions(onCheckForUpdates = { asked++ }), onDismiss = {})
            }
        }

        compose.onNodeWithText("Проверить обновления").performClick()

        compose.runOnIdle { assertEquals(1, asked) }
        compose.onNodeWithText("Установлена последняя версия").assertExists()
    }

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun lying() = theFirstPageChecks()

    @Test
    @Config(qualifiers = "w720dp-h1280dp-port-xhdpi")
    fun standing() = theFirstPageChecks()
}
