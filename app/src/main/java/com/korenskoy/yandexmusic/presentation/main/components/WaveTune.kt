package com.korenskoy.yandexmusic.presentation.main.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.only
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korenskoy.yandexmusic.R
import com.korenskoy.yandexmusic.domain.model.WaveDiversity
import com.korenskoy.yandexmusic.domain.model.WaveLanguage
import com.korenskoy.yandexmusic.domain.model.WaveMood
import com.korenskoy.yandexmusic.domain.model.WaveStyle
import com.korenskoy.yandexmusic.domain.model.WaveTuning
import com.korenskoy.yandexmusic.presentation.hifi.HiFi
import com.korenskoy.yandexmusic.presentation.hifi.HiFiType

// My Wave's character, mood and language: chips under the wave's title, a sheet on a phone, a panel
// on a side and in the car. A wave by a track gets "Back to My Wave" next to them.

@Composable
private fun WaveDiversity.label(): String = stringResource(
    when (this) {
        WaveDiversity.FAVORITE -> R.string.wave_diversity_favorite
        WaveDiversity.DISCOVER -> R.string.wave_diversity_discover
        WaveDiversity.POPULAR -> R.string.wave_diversity_popular
        WaveDiversity.KIDS -> R.string.wave_diversity_kids
        WaveDiversity.ANY -> R.string.wave_any_neuter
    }
)

@Composable
private fun WaveMood.label(): String = stringResource(
    when (this) {
        WaveMood.ACTIVE -> R.string.wave_mood_active
        WaveMood.FUN -> R.string.wave_mood_fun
        WaveMood.CALM -> R.string.wave_mood_calm
        WaveMood.SAD -> R.string.wave_mood_sad
        WaveMood.ANY -> R.string.wave_any_neuter
    }
)

@Composable
private fun WaveLanguage.label(): String = stringResource(
    when (this) {
        WaveLanguage.RUSSIAN -> R.string.wave_language_russian
        WaveLanguage.FOREIGN -> R.string.wave_language_foreign
        WaveLanguage.NO_WORDS -> R.string.wave_language_no_words
        WaveLanguage.ANY -> R.string.wave_any_masculine
    }
)

@Composable
private fun WaveStyle.label(): String = stringResource(
    when (this) {
        WaveStyle.ANY -> R.string.wave_any_masculine
        WaveStyle.ROCK -> R.string.wave_style_rock
        WaveStyle.RAP -> R.string.wave_style_rap
        WaveStyle.POP -> R.string.wave_style_pop
        WaveStyle.ELECTRONIC -> R.string.wave_style_electronic
        WaveStyle.RUS_ROCK -> R.string.wave_style_rus_rock
        WaveStyle.JAZZ -> R.string.wave_style_jazz
        WaveStyle.CLASSICAL -> R.string.wave_style_classical
        WaveStyle.METAL -> R.string.wave_style_metal
        WaveStyle.INDIE -> R.string.wave_style_indie
        WaveStyle.CHANSON -> R.string.wave_style_chanson
    }
)

/** "Незнакомое · Бодрое · Русский · Рок": only what differs from "any"; null when nothing does. */
@Composable
fun waveTuningSummary(tuning: WaveTuning): String? {
    val parts = buildList {
        if (tuning.diversity != WaveDiversity.ANY) add(tuning.diversity.label())
        if (tuning.mood != WaveMood.ANY) add(tuning.mood.label())
        if (tuning.language != WaveLanguage.ANY) add(tuning.language.label())
        if (tuning.style != WaveStyle.ANY) add(tuning.style.label())
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
fun WavePill(
    icon: ImageVector,
    text: String,
    active: Boolean,
    height: Dp,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    /** False on a crowded row: the word alone, so every pill says its whole name. */
    showIcon: Boolean = true
) {
    val palette = HiFi.palette
    val shape = RoundedCornerShape(height / 2)
    val contentColor = if (active) {
        if (palette.isDark) Color.White else palette.ground
    } else {
        palette.textPrimary
    }
    Row(
        modifier
            .heightIn(min = height)
            .clip(shape)
            .then(
                if (active) {
                    if (palette.isDark) {
                        Modifier.background(Brush.radialGradient(listOf(Color(0xFF2F333E), Color(0xFF16181E)))).border(1.dp, Color(0x8CC9CED8), shape)
                    } else {
                        Modifier.background(palette.textPrimary.copy(alpha = 0.90f)).border(1.dp, palette.textPrimary, shape)
                    }
                } else {
                    Modifier.background(palette.pillFill).border(1.dp, palette.glassBorder, shape)
                }
            )
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .padding(start = if (showIcon) height * 0.3f else height * 0.42f, end = height * 0.42f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(height * 0.5f))
            Spacer(Modifier.width(height * 0.2f))
        }
        BasicText(
            text,
            style = TextStyle(color = contentColor, fontSize = fontSize, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = fontSize * 0.8f, maxFontSize = fontSize, stepSize = 0.5.sp),
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

private data class TuneGroupSpec(
    val title: String,
    val options: List<String>,
    val selected: Int,
    val allowStrip: Boolean,
    val onSelect: (Int) -> Unit
)

/** Four choices, each a row/flow of options: [segments] lays short rows as one strip (side panels, the car); style always wraps in FlowRow. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveTuneChoices(
    tuning: WaveTuning,
    onChange: (WaveTuning) -> Unit,
    segments: Boolean,
    optionHeight: Dp = 44.dp,
    fontSize: TextUnit = 15.sp,
    captionSize: TextUnit = 12.sp,
    gap: Dp = 18.dp
) {
    val groups = listOf(
        TuneGroupSpec(
            title = stringResource(R.string.wave_group_diversity),
            options = WaveDiversity.entries.map { it.label() },
            selected = WaveDiversity.entries.indexOf(tuning.diversity),
            allowStrip = true,
            onSelect = { i -> onChange(tuning.copy(diversity = WaveDiversity.entries[i])) }
        ),
        TuneGroupSpec(
            title = stringResource(R.string.wave_group_mood),
            options = WaveMood.entries.map { it.label() },
            selected = WaveMood.entries.indexOf(tuning.mood),
            allowStrip = true,
            onSelect = { i -> onChange(tuning.copy(mood = WaveMood.entries[i])) }
        ),
        TuneGroupSpec(
            title = stringResource(R.string.wave_group_language),
            options = WaveLanguage.entries.map { it.label() },
            selected = WaveLanguage.entries.indexOf(tuning.language),
            allowStrip = true,
            onSelect = { i -> onChange(tuning.copy(language = WaveLanguage.entries[i])) }
        ),
        TuneGroupSpec(
            title = stringResource(R.string.wave_group_style),
            options = WaveStyle.entries.map { it.label() },
            selected = WaveStyle.entries.indexOf(tuning.style),
            allowStrip = false,
            onSelect = { i -> onChange(tuning.copy(style = WaveStyle.entries[i])) }
        )
    )
    groups.forEach { group ->
        val selected = group.selected
        val select = group.onSelect
        val options = group.options
        val chipHeight = if (group.allowStrip) optionHeight else optionHeight.coerceAtMost(38.dp)
        Text(group.title.uppercase(), style = HiFiType.SectionCaps.copy(fontSize = captionSize), modifier = Modifier.padding(top = gap, bottom = 10.dp))
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val words = remember(options, fontSize, density) {
            options.map { option ->
                val text = measurer.measure(option, TextStyle(fontSize = fontSize, fontWeight = FontWeight.ExtraBold), maxLines = 1).size.width
                with(density) { text.toDp() + TUNE_OPTION_PADDING * 2 }
            }
        }
        val tick = with(density) { fontSize.toDp() } + 2.dp + 4.dp
        val needed = words.mapIndexed { i, w -> if (i == selected) w + tick else w }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fitsStrip = needed.fold(8.dp) { sum, w -> sum + w + 2.dp } <= maxWidth
            if (segments && group.allowStrip && fitsStrip) {
                TuneStrip(options, selected, select, optionHeight, fontSize, group.title, needed)
            } else {
                FlowRow(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEachIndexed { index, option -> TuneChip(option, index == selected, chipHeight, fontSize) { select(index) } }
                }
            }
        }
    }
}

@Composable
private fun TuneChip(text: String, selected: Boolean, height: Dp, fontSize: TextUnit, onClick: () -> Unit) {
    val palette = HiFi.palette
    val shape = RoundedCornerShape(height / 2)
    val pickedBrush = remember(palette) {
        if (palette.isDark) Brush.verticalGradient(listOf(palette.onMetal, palette.steelEdge))
        else Brush.verticalGradient(listOf(Color(0xFF1D2230), Color(0xFF11141C)))
    }
    val pickedBorder = if (palette.isDark) palette.onMetal else palette.accent
    Box(
        Modifier
            .heightIn(min = height)
            .clip(shape)
            .then(
                if (selected) Modifier.background(pickedBrush).border(1.dp, pickedBorder, shape)
                else Modifier.background(palette.pillFill).border(1.dp, palette.glassBorder, shape)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = height * 0.38f),
        contentAlignment = Alignment.Center
    ) {
        TuneLabel(text, selected, fontSize, palette.textPrimary.copy(alpha = 0.86f))
    }
}

/** One strip; each option takes room by the width of its word (bold and ticked, as when picked): none is cut. */
@Composable
private fun TuneStrip(options: List<String>, selected: Int, onSelect: (Int) -> Unit, height: Dp, fontSize: TextUnit, label: String, widths: List<Dp>) {
    val palette = HiFi.palette
    val inner = height - 8.dp
    val troughFill = if (palette.isDark) Color.Black.copy(alpha = 0.42f) else palette.hairline.copy(alpha = 0.14f)
    val pickedBrush = remember(palette) {
        if (palette.isDark) Brush.verticalGradient(listOf(palette.onMetal, palette.steelEdge))
        else Brush.verticalGradient(listOf(Color(0xFF1D2230), Color(0xFF11141C)))
    }
    val pickedBorder = if (palette.isDark) palette.onMetal else palette.accent
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(troughFill)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(height / 2))
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { index, option ->
            val on = index == selected
            val shape = RoundedCornerShape(inner / 2)
            Box(
                Modifier
                    // Room for the tick, so a picked word is not cut
                    .weight(widths.getOrElse(index) { option.length.dp }.value)
                    .fillMaxHeight()
                    .clip(shape)
                    .then(if (on) Modifier.background(pickedBrush).border(1.dp, pickedBorder, shape) else Modifier)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                TuneLabel(option, on, fontSize, palette.textPrimary.copy(alpha = 0.78f))
            }
        }
    }
}

@Composable
private fun TuneLabel(text: String, picked: Boolean, fontSize: TextUnit, color: Color) {
    val pickedTextColor = if (HiFi.palette.isDark) Color(0xFF0B0D12) else Color.White
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (picked) {
            val tick = with(LocalDensity.current) { fontSize.toDp() }
            Icon(Icons.Rounded.Check, contentDescription = null, tint = pickedTextColor, modifier = Modifier.size(tick + 2.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            color = if (picked) pickedTextColor else color,
            fontSize = fontSize,
            fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Room around a word of an option, each side: the words of a strip fit whole with it. */
private val TUNE_OPTION_PADDING = 8.dp

/** The side panel's width on a screen [screenWidth] wide: 45% of it, at least 360 and at most 520 dp. Pure; unit-tested. */
fun sidePanelWidth(screenWidth: Dp): Dp = (screenWidth * 0.45f).coerceIn(360.dp, 520.dp).coerceAtMost(screenWidth)

