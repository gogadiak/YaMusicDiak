package com.korenskoy.yandexmusic.presentation.main.components

import androidx.annotation.StringRes
import com.korenskoy.yandexmusic.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(@param:StringRes val title: Int, val icon: ImageVector, val route: String) {
    HOME(R.string.tab_wave, Icons.Rounded.Waves, "home"),
    SEARCH(R.string.tab_search, Icons.Rounded.Search, "search"),
    LIBRARY(R.string.tab_music, Icons.Rounded.LibraryMusic, "library"),
    RADIO(R.string.tab_radio, Icons.Rounded.Radio, "radio"),
    CAR(R.string.tab_car, Icons.Rounded.DirectionsCar, "car")
}

