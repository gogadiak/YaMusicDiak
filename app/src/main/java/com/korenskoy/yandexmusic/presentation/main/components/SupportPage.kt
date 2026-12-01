package com.korenskoy.yandexmusic.presentation.main.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.presentation.hifi.HiFi

/** The note under «О приложении»: unofficial, not affiliated with Yandex. */
@Composable
internal fun SupportDisclaimer(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.support_disclaimer),
        color = HiFi.palette.textPrimary.copy(alpha = 0.46f), fontSize = 11.sp, lineHeight = 15.sp,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)
    )
}
