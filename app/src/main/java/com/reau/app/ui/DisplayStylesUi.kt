@file:Suppress("TooManyFunctions", "LongMethod", "CyclomaticComplexMethod")

package com.reau.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.settings.REauSettings
import com.reau.app.video.DashGlass
import com.reau.app.video.DashHudRenderer
import com.reau.app.video.DashVisualStyle
import com.reau.app.video.DashVisualStyle.AccentLook
import com.reau.app.video.DashVisualStyle.ClockLook
import com.reau.app.video.DashVisualStyle.ClockSpot
import com.reau.app.video.DashVisualStyle.DashHudState
import com.reau.app.video.DashVisualStyle.DashOpeningStyle
import com.reau.app.video.DashVisualStyle.DashTheme
import com.reau.app.video.DashVisualStyle.SpeedLook
import com.reau.app.video.WelcomeBadge
import java.time.LocalDate
import java.time.LocalTime

private fun dashThemeLabelRes(theme: DashTheme): Int = when (theme) {
    DashTheme.CLASSIC_AURUM -> R.string.ds_theme_aurum
    DashTheme.STEALTH_MINIMAL -> R.string.ds_theme_stealth
    DashTheme.RALLY_LCD -> R.string.ds_theme_rally
    DashTheme.NIGHT_NEON -> R.string.ds_theme_neon
    DashTheme.TOURING_TEAL -> R.string.ds_theme_touring
    DashTheme.HIGH_CONTRAST_DAY -> R.string.ds_theme_day
    DashTheme.CUSTOM -> R.string.ds_theme_custom
}

private fun clockLookLabelRes(look: ClockLook): Int = when (look) {
    ClockLook.CLASSIC -> R.string.ds_clock_classic
    ClockLook.MINIMAL -> R.string.ds_clock_minimal
    ClockLook.GLASS -> R.string.ds_clock_glass
    ClockLook.NEON -> R.string.ds_clock_neon
    ClockLook.LCD -> R.string.ds_clock_lcd
    ClockLook.CHIPS -> R.string.ds_clock_chips
}

private fun speedLookLabelRes(look: SpeedLook): Int = when (look) {
    SpeedLook.OFF -> R.string.tier_off
    SpeedLook.DIGITAL_PILL -> R.string.ds_speed_pill
    SpeedLook.BOLD_CORNER -> R.string.ds_speed_bold
    SpeedLook.RALLY_BAR -> R.string.ds_speed_rally
    SpeedLook.MINIMAL_ARC -> R.string.ds_speed_arc
    SpeedLook.RETRO_LCD -> R.string.ds_speed_lcd
}

private fun openingStyleLabelRes(style: DashOpeningStyle): Int = when (style) {
    DashOpeningStyle.TEXT_ONLY -> R.string.ds_open_text
    DashOpeningStyle.HIMALAYAN_450 -> R.string.ds_open_himalayan
    DashOpeningStyle.GUERRILLA_450 -> R.string.ds_open_guerrilla
    DashOpeningStyle.BEAR_650 -> R.string.ds_open_bear
}

private fun clockSpotRes(spot: ClockSpot): Int = when (spot) {
    ClockSpot.BOTTOM_CENTER -> R.string.tier_clock_bottom
    ClockSpot.TOP_CENTER -> R.string.tier_clock_top
    ClockSpot.TOP_LEFT -> R.string.tier_clock_left
    ClockSpot.TOP_RIGHT -> R.string.tier_clock_right
    ClockSpot.HIDDEN -> R.string.tier_clock_hidden
}

private fun accentLookRes(look: AccentLook): Int = when (look) {
    AccentLook.AMBER -> R.string.tier_look_amber
    AccentLook.GOLD -> R.string.ds_look_gold
    AccentLook.ICE_WHITE -> R.string.tier_look_white
    AccentLook.EMERALD -> R.string.tier_look_emerald
    AccentLook.CYAN -> R.string.tier_look_cyan
    AccentLook.MINT -> R.string.ds_look_mint
    AccentLook.ROSE -> R.string.ds_look_rose
    AccentLook.LIME -> R.string.ds_look_lime
    AccentLook.ORANGE -> R.string.ds_look_orange
    AccentLook.CRIMSON -> R.string.tier_look_crimson
}

/**
 * Full Display Styles studio dialog with live curved Himalayan 450 dome preview, 1-tap theme
 * presets, ClockSpot styles/options, SpeedLook + silent overspeed tint, cyan calibration outline,
 * 10-color accent swatch row, and custom vector bike startup welcome card preview.
 */
@Composable
internal fun DisplayStylesDialog(
    s: REauSettings,
    onSave: (REauSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var theme by remember { mutableStateOf(s.dashTheme) }
    var template by remember { mutableStateOf(s.greetingTemplate) }
    var durationSec by remember { mutableIntStateOf(s.greetingDurationSec) }
    var clockEnabled by remember { mutableStateOf(s.dashClockEnabled) }
    var clockSpot by remember { mutableStateOf(s.dashClockSpot) }
    var clockLook by remember { mutableStateOf(s.dashClockLook) }
    var clock24h by remember { mutableStateOf(s.dashClock24h) }
    var clockSeconds by remember { mutableStateOf(s.dashClockSeconds) }
    var clockShowDate by remember { mutableStateOf(s.dashClockShowDate) }
    var clockShowBattery by remember { mutableStateOf(s.dashClockShowBattery) }
    var speedLook by remember { mutableStateOf(s.dashSpeedLook) }
    var speedLimit by remember { mutableIntStateOf(s.dashSpeedLimitKmh) }
    var accentLook by remember { mutableStateOf(s.dashAccentLook) }
    var calibration by remember { mutableStateOf(s.dashCalibrationFrame) }
    var openingStyle by remember { mutableStateOf(s.dashOpeningStyle) }

    val sampleTime = remember(clock24h, clockSeconds) {
        DashVisualStyle.formatClockText(LocalTime.of(14, 35, 28), clock24h, clockSeconds)
    }
    val sampleDate = remember { DashVisualStyle.formatDateText(LocalDate.of(2026, 12, 30)) }
    val previewState = remember(
        calibration, clockEnabled, clockSpot, clockLook, clock24h, clockSeconds,
        clockShowDate, clockShowBattery, speedLook, speedLimit, accentLook, sampleTime,
    ) {
        DashHudState(
            semicircleMask = true,
            calibrationFrame = calibration,
            clockEnabled = clockEnabled,
            clockSpot = clockSpot,
            clockLook = clockLook,
            clock24h = clock24h,
            clockSeconds = clockSeconds,
            clockShowDate = clockShowDate,
            clockShowBattery = clockShowBattery,
            speedLook = speedLook,
            speedLimitKmh = speedLimit,
            accentLook = accentLook,
            timeText = sampleTime,
            dateText = sampleDate,
            batteryPercent = 72,
            speedKmh = if (speedLimit in 1..65) speedLimit + 8 else 64,
        )
    }
    val previewBmp = remember(previewState) {
        DashHudRenderer.renderDomePreview(DashGlass.FRAME_W, DashGlass.FRAME_H, previewState)
    }
    val welcomeSampleText = remember(template, s.riderName) {
        WelcomeBadge.format(
            s.riderName,
            namedFormat = { "Welcome $it" },
            fallback = "Welcome Rider",
            customTemplate = template,
        )
    }
    val welcomeBmp = remember(openingStyle, accentLook, welcomeSampleText) {
        if (openingStyle == DashOpeningStyle.TEXT_ONLY) {
            null
        } else {
            DashHudRenderer.renderWelcomeCard(welcomeSampleText, openingStyle, accentLook.argb)
        }
    }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ds_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.ds_preview_label), style = MaterialTheme.typography.labelMedium)
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.ds_preview_label),
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(DashGlass.FRAME_W.toFloat() / DashGlass.FRAME_H.toFloat())
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                )
                if (welcomeBmp != null) {
                    Image(
                        bitmap = welcomeBmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.ds_opening_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(0xFF101012)),
                    )
                }

                // 1-Tap Theme Presets
                Text(stringResource(R.string.ds_themes_title), style = MaterialTheme.typography.titleSmall)
                ChipRow(
                    items = DashTheme.entries,
                    selected = theme,
                    labelOf = { stringResource(dashThemeLabelRes(it)) },
                    onPick = { picked ->
                        theme = picked
                        if (picked != DashTheme.CUSTOM) {
                            clockLook = picked.clockLook
                            clockSpot = picked.clockSpot
                            speedLook = picked.speedLook
                            accentLook = picked.accentLook
                            openingStyle = picked.openingStyle
                            clockEnabled = picked.clockEnabled
                        }
                    },
                )

                HorizontalDivider()
                // Calibration frame toggle
                ToggleRow(stringResource(R.string.ds_calibration_title), calibration) { calibration = it }
                Text(stringResource(R.string.ds_calibration_sub), style = MaterialTheme.typography.bodySmall)

                HorizontalDivider()
                // ClockSpot controls
                Text(stringResource(R.string.ds_clock_section), style = MaterialTheme.typography.titleSmall)
                ToggleRow(stringResource(R.string.ds_clock_enable), clockEnabled) {
                    clockEnabled = it
                    theme = DashTheme.CUSTOM
                }
                ChipRow(
                    items = ClockSpot.entries,
                    selected = clockSpot,
                    labelOf = { stringResource(clockSpotRes(it)) },
                    onPick = {
                        clockSpot = it
                        theme = DashTheme.CUSTOM
                    },
                )
                ChipRow(
                    items = ClockLook.entries,
                    selected = clockLook,
                    labelOf = { stringResource(clockLookLabelRes(it)) },
                    onPick = {
                        clockLook = it
                        theme = DashTheme.CUSTOM
                    },
                )
                ToggleRow(stringResource(R.string.ds_clock_24h), clock24h) { clock24h = it }
                ToggleRow(stringResource(R.string.ds_clock_seconds), clockSeconds) { clockSeconds = it }
                ToggleRow(stringResource(R.string.ds_clock_date), clockShowDate) { clockShowDate = it }
                ToggleRow(stringResource(R.string.ds_clock_battery), clockShowBattery) { clockShowBattery = it }

                HorizontalDivider()
                // SpeedLook controls
                Text(stringResource(R.string.ds_speed_section), style = MaterialTheme.typography.titleSmall)
                ChipRow(
                    items = SpeedLook.entries,
                    selected = speedLook,
                    labelOf = { stringResource(speedLookLabelRes(it)) },
                    onPick = {
                        speedLook = it
                        theme = DashTheme.CUSTOM
                    },
                )
                val limitLabel = if (speedLimit == 0) {
                    stringResource(R.string.ds_speed_limit_off)
                } else {
                    stringResource(R.string.ds_speed_limit_val, speedLimit)
                }
                Text(limitLabel, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        speedLimit = if (speedLimit <= 30) 0 else (speedLimit - 10)
                    }) { Text("-10") }
                    TextButton(onClick = {
                        speedLimit = if (speedLimit == 0) 60 else (speedLimit + 10).coerceAtMost(200)
                    }) { Text("+10") }
                    TextButton(onClick = { speedLimit = 0 }) { Text(stringResource(R.string.tier_off)) }
                }

                HorizontalDivider()
                // 10-color Dash Accent Swatches
                Text(stringResource(R.string.tier_accent_look_title), style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (look in AccentLook.entries) {
                        val isSelected = look == accentLook
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    accentLook = look
                                    theme = DashTheme.CUSTOM
                                }
                                .padding(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(look.argb))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    ),
                            )
                            Text(stringResource(accentLookRes(look)), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                HorizontalDivider()
                // Startup Greeting & Vector Bike Card
                Text(stringResource(R.string.ds_opening_title), style = MaterialTheme.typography.titleSmall)
                ChipRow(
                    items = DashOpeningStyle.entries,
                    selected = openingStyle,
                    labelOf = { stringResource(openingStyleLabelRes(it)) },
                    onPick = {
                        openingStyle = it
                        theme = DashTheme.CUSTOM
                    },
                )
                OutlinedTextField(
                    value = template,
                    onValueChange = { if (it.length <= WelcomeBadge.MAX_TEMPLATE_LEN) template = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tier_greeting_template_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.tier_greeting_duration, durationSec),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        durationSec = (durationSec - 1).coerceIn(WelcomeBadge.DURATION_SEC_RANGE)
                    }) { Text("-1s") }
                    TextButton(onClick = {
                        durationSec = (durationSec + 1).coerceIn(WelcomeBadge.DURATION_SEC_RANGE)
                    }) { Text("+1s") }
                    TextButton(onClick = { durationSec = WelcomeBadge.DEFAULT_DURATION_SEC }) {
                        Text(stringResource(R.string.tier_reset))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    s.copy(
                        dashTheme = theme,
                        greetingTemplate = template.trim().take(WelcomeBadge.MAX_TEMPLATE_LEN),
                        greetingDurationSec = durationSec.coerceIn(WelcomeBadge.DURATION_SEC_RANGE),
                        dashClockEnabled = clockEnabled,
                        dashClockSpot = clockSpot,
                        dashClockLook = clockLook,
                        dashClock24h = clock24h,
                        dashClockSeconds = clockSeconds,
                        dashClockShowDate = clockShowDate,
                        dashClockShowBattery = clockShowBattery,
                        dashSpeedLook = speedLook,
                        dashSpeedLimitKmh = speedLimit.coerceIn(DashVisualStyle.SPEED_LIMIT_RANGE),
                        dashAccentLook = accentLook,
                        dashCalibrationFrame = calibration,
                        dashOpeningStyle = openingStyle,
                    ),
                )
                onDismiss()
            }) { Text(stringResource(R.string.enh_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_cancel)) } },
    )
}

@Composable
private fun <T> ChipRow(
    items: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (item in items) {
            val active = item == selected
            Text(
                text = labelOf(item),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable { onPick(item) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
