@file:Suppress("TooManyFunctions", "LongMethod", "CyclomaticComplexMethod")

package com.reau.app.ui

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.core.net.toUri
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.reau.app.R
import com.reau.app.data.FuelCostStore
import com.reau.app.data.FuelCostTracker
import com.reau.app.data.RideHistory
import com.reau.app.data.RideHistoryStore
import com.reau.app.navigation.SharedPlaceParser
import com.reau.app.navigation.SharedPlacesStore
import com.reau.app.phone.HeadsetBatteryReader
import com.reau.app.safety.CrashDetector
import com.reau.app.settings.REauSettings
import com.reau.app.settings.RiderProfile
import com.reau.app.settings.RiderProfileStore
import com.reau.app.video.DashVisualStyle
import com.reau.app.video.TelemetryOverlayRenderer
import com.reau.app.video.WelcomeBadge
import com.reau.app.weather.RainSoonChecker
import com.reau.app.weather.WeatherKeeper
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

private val COLOR_OK = Color(0xFF3ECF8E)
private val COLOR_WARN = Color(0xFFFFB300)
private val COLOR_DANGER = Color(0xFFFF6B6B)

internal fun searchTargetLabelRes(target: SettingsSearch.Target): Int = when (target) {
    SettingsSearch.Target.RIDER_NAME -> R.string.rider_name_title
    SettingsSearch.Target.APP_COLOR -> R.string.accent_color_title
    SettingsSearch.Target.SEMICIRCLE_MODE -> R.string.semicircle_display_title
    SettingsSearch.Target.DASH_STYLE -> R.string.tier_dash_style_title
    SettingsSearch.Target.GREETING -> R.string.tier_greeting_title
    SettingsSearch.Target.QUIET_RIDING -> R.string.tier_quiet_title
    SettingsSearch.Target.RIDER_PROFILE -> R.string.tier_profile_title
    SettingsSearch.Target.FUEL_COST -> R.string.tier_fuel_title
    SettingsSearch.Target.RIDE_HISTORY -> R.string.tier_rides_title
    SettingsSearch.Target.CRASH_DETECTION -> R.string.tier_crash_title
    SettingsSearch.Target.RAIN_ALERT -> R.string.tier_rain_title
    SettingsSearch.Target.SHARED_PLACES -> R.string.tier_places_title
    SettingsSearch.Target.TELEMETRY_OVERLAY -> R.string.tier_hud_title
    SettingsSearch.Target.HEADSET_BATTERY -> R.string.tier_headset_title
}

private fun clockSpotLabelRes(spot: DashVisualStyle.ClockSpot): Int = when (spot) {
    DashVisualStyle.ClockSpot.BOTTOM_CENTER -> R.string.tier_clock_bottom
    DashVisualStyle.ClockSpot.TOP_CENTER -> R.string.tier_clock_top
    DashVisualStyle.ClockSpot.TOP_LEFT -> R.string.tier_clock_left
    DashVisualStyle.ClockSpot.TOP_RIGHT -> R.string.tier_clock_right
    DashVisualStyle.ClockSpot.HIDDEN -> R.string.tier_clock_hidden
}

private fun accentLookLabelRes(look: DashVisualStyle.AccentLook): Int = when (look) {
    DashVisualStyle.AccentLook.AMBER -> R.string.tier_look_amber
    DashVisualStyle.AccentLook.GOLD -> R.string.ds_look_gold
    DashVisualStyle.AccentLook.ICE_WHITE -> R.string.tier_look_white
    DashVisualStyle.AccentLook.EMERALD -> R.string.tier_look_emerald
    DashVisualStyle.AccentLook.CYAN -> R.string.tier_look_cyan
    DashVisualStyle.AccentLook.MINT -> R.string.ds_look_mint
    DashVisualStyle.AccentLook.ROSE -> R.string.ds_look_rose
    DashVisualStyle.AccentLook.LIME -> R.string.ds_look_lime
    DashVisualStyle.AccentLook.ORANGE -> R.string.ds_look_orange
    DashVisualStyle.AccentLook.CRIMSON -> R.string.tier_look_crimson
}

private fun paperLabelRes(kind: RiderProfile.PaperKind): Int = when (kind) {
    RiderProfile.PaperKind.RC -> R.string.tier_paper_rc
    RiderProfile.PaperKind.INSURANCE -> R.string.tier_paper_insurance
    RiderProfile.PaperKind.PUC -> R.string.tier_paper_puc
    RiderProfile.PaperKind.LICENSE -> R.string.tier_paper_license
    RiderProfile.PaperKind.ROADSIDE -> R.string.tier_paper_roadside
}

internal fun isDndPolicyGranted(context: Context): Boolean {
    val nm = context.getSystemService(NotificationManager::class.java)
    return nm?.isNotificationPolicyAccessGranted == true
}

internal fun openDndPolicySettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

internal fun readHeadsetSummary(context: Context): String {
    val readings = HeadsetBatteryReader.readConnected(context)
    return HeadsetBatteryReader.formatSummary(readings) ?: context.getString(R.string.tier_headset_none)
}

@Composable
internal fun SettingsSearchBar(onSelect: (SettingsSearch.Target) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(query) { SettingsSearch.search(query) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text(stringResource(R.string.tier_search_hint)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { query = "" }) {
                        Text(stringResource(R.string.tier_clear))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isNotBlank() && matches.isEmpty()) {
            Text(
                text = stringResource(R.string.tier_search_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        for (target in matches) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable {
                        query = ""
                        onSelect(target)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(searchTargetLabelRes(target)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
internal fun GreetingAndDashStyleDialog(
    s: REauSettings,
    onSave: (REauSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var template by remember { mutableStateOf(s.greetingTemplate) }
    var durationSec by remember { mutableIntStateOf(s.greetingDurationSec) }
    var clockSpot by remember { mutableStateOf(s.dashClockSpot) }
    var accentLook by remember { mutableStateOf(s.dashAccentLook) }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_greeting_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                HorizontalDivider()
                Text(stringResource(R.string.tier_clock_spot_title), style = MaterialTheme.typography.titleSmall)
                for (spot in DashVisualStyle.ClockSpot.entries) {
                    SelectableRow(
                        label = stringResource(clockSpotLabelRes(spot)),
                        selected = spot == clockSpot,
                        onClick = { clockSpot = spot },
                    )
                }
                HorizontalDivider()
                Text(stringResource(R.string.tier_accent_look_title), style = MaterialTheme.typography.titleSmall)
                for (look in DashVisualStyle.AccentLook.entries) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .border(
                                width = if (look == accentLook) 2.dp else 1.dp,
                                color = if (look == accentLook) Color(look.argb) else MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.small,
                            )
                            .clickable { accentLook = look }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(look.argb)),
                        )
                        Text(stringResource(accentLookLabelRes(look)), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    s.copy(
                        greetingTemplate = template.trim().take(WelcomeBadge.MAX_TEMPLATE_LEN),
                        greetingDurationSec = durationSec.coerceIn(WelcomeBadge.DURATION_SEC_RANGE),
                        dashClockSpot = clockSpot,
                        dashAccentLook = accentLook,
                    ),
                )
                onDismiss()
            }) { Text(stringResource(R.string.enh_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_cancel)) } },
    )
}

@Composable
internal fun QuietRidingDialog(
    s: REauSettings,
    onChange: (REauSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val granted = isDndPolicyGranted(context)
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_quiet_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.tier_quiet_sub), style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.tier_quiet_title), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = s.quietRiding, onCheckedChange = { onChange(s.copy(quietRiding = it)) })
                }
                Text(
                    text = stringResource(if (granted) R.string.tier_dnd_granted else R.string.tier_dnd_needed),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (granted) COLOR_OK else COLOR_WARN,
                )
                if (!granted) {
                    TextButton(onClick = { openDndPolicySettings(context) }) {
                        Text(stringResource(R.string.tier_dnd_open))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun HeadsetBatteryDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf(readHeadsetSummary(context)) }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_headset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_headset_sub), style = MaterialTheme.typography.bodySmall)
                Text(summary, style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = {
            TextButton(onClick = { summary = readHeadsetSummary(context) }) {
                Text(stringResource(R.string.tier_refresh))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun RiderProfileDialog(say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RiderProfileStore.open(context) }
    val loaded = remember { store.load() }
    var bikeModel by remember { mutableStateOf(loaded.bikeModel) }
    var plate by remember { mutableStateOf(loaded.plateLabel) }
    var odoText by remember { mutableStateOf(if (loaded.odometerKm > 0) loaded.odometerKm.toString() else "") }
    var serviceText by remember { mutableStateOf(if (loaded.nextServiceKm > 0) loaded.nextServiceKm.toString() else "") }
    var blood by remember { mutableStateOf(loaded.bloodGroup) }
    var iceName by remember { mutableStateOf(loaded.emergencyName) }
    var icePhone by remember { mutableStateOf(loaded.emergencyPhone) }
    var notes by remember { mutableStateOf(loaded.medicalNotes) }
    var papers by remember { mutableStateOf(loaded.papers) }
    val today = remember { LocalDate.now() }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_profile_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_profile_local_note), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = bikeModel,
                    onValueChange = { bikeModel = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tier_bike_model)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tier_plate)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = odoText,
                        onValueChange = { odoText = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(stringResource(R.string.tier_odo_km)) },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = serviceText,
                        onValueChange = { serviceText = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(stringResource(R.string.tier_next_service_km)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider()
                Text(stringResource(R.string.tier_ice_header), style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (bg in RiderProfile.BloodGroup.entries) {
                        val selected = bg == blood
                        Text(
                            text = bg.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .clickable { blood = bg }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = iceName,
                    onValueChange = { iceName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tier_ice_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = icePhone,
                    onValueChange = { icePhone = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    label = { Text(stringResource(R.string.tier_ice_phone)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    maxLines = 2,
                    label = { Text(stringResource(R.string.tier_medical_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider()
                Text(stringResource(R.string.tier_papers_header), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { launchPackageOrStore(context, RiderProfile.DIGILOCKER_PACKAGE) }) {
                        Text(stringResource(R.string.tier_open_digilocker))
                    }
                    TextButton(onClick = { launchPackageOrStore(context, RiderProfile.MPARIVAHAN_PACKAGE) }) {
                        Text(stringResource(R.string.tier_open_mparivahan))
                    }
                }
                for (paper in papers) {
                    val state = RiderProfile.dueState(paper.expiryIso, today)
                    val color = when (state) {
                        RiderProfile.DueState.EXPIRED -> COLOR_DANGER
                        RiderProfile.DueState.DUE_SOON -> COLOR_WARN
                        RiderProfile.DueState.OK -> COLOR_OK
                        RiderProfile.DueState.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val statusText = when (state) {
                        RiderProfile.DueState.EXPIRED -> stringResource(R.string.tier_due_expired)
                        RiderProfile.DueState.DUE_SOON -> stringResource(R.string.tier_due_soon)
                        RiderProfile.DueState.OK -> stringResource(R.string.tier_due_ok)
                        RiderProfile.DueState.NONE -> ""
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(paperLabelRes(paper.kind)), style = MaterialTheme.typography.labelLarge)
                            if (statusText.isNotEmpty()) {
                                Text(statusText, style = MaterialTheme.typography.labelSmall, color = color)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = paper.reference,
                                onValueChange = { ref ->
                                    papers = papers.map { if (it.kind == paper.kind) it.copy(reference = ref) else it }
                                },
                                singleLine = true,
                                label = { Text(stringResource(R.string.tier_paper_ref)) },
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = paper.expiryIso,
                                onValueChange = { exp ->
                                    papers = papers.map { if (it.kind == paper.kind) it.copy(expiryIso = exp) else it }
                                },
                                singleLine = true,
                                label = { Text(stringResource(R.string.tier_paper_expiry)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                store.save(
                    RiderProfile.Profile(
                        bikeModel = bikeModel,
                        plateLabel = plate,
                        odometerKm = odoText.toIntOrNull() ?: 0,
                        nextServiceKm = serviceText.toIntOrNull() ?: 0,
                        bloodGroup = blood,
                        emergencyName = iceName,
                        emergencyPhone = icePhone,
                        medicalNotes = notes,
                        papers = papers,
                    ),
                )
                say(context.getString(R.string.enh_saved))
                onDismiss()
            }) { Text(stringResource(R.string.enh_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun FuelCostDialog(say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { FuelCostStore.open(context) }
    var entries by remember { mutableStateOf(store.load()) }
    var odoText by remember { mutableStateOf("") }
    var litersText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    val monthPrefix = remember { LocalDate.now().toString().take(7) }
    val summary = remember(entries) { FuelCostTracker.summarize(entries, monthPrefix) }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_fuel_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val kmL = summary.avgKmPerLiter?.let { String.format(Locale.US, "%.1f km/L", it) } ?: "--"
                val costKm = summary.costPerKm?.let { String.format(Locale.US, "%.2f /km", it) } ?: "--"
                val monthStr = String.format(Locale.US, "%.0f", summary.monthCost)
                Text(
                    text = stringResource(R.string.tier_fuel_summary, kmL, costKm, monthStr),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = odoText,
                        onValueChange = { odoText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text(stringResource(R.string.tier_odo_km)) },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { litersText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text(stringResource(R.string.tier_fuel_liters)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text(stringResource(R.string.tier_fuel_cost)) },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.tier_note_hint)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val odo = odoText.toDoubleOrNull()
                        val liters = litersText.toDoubleOrNull()
                        val cost = costText.toDoubleOrNull()
                        val hasReading = odo != null && liters != null && liters > 0.0
                        if (hasReading && cost != null) {
                            val item = FuelCostTracker.Entry(
                                id = "f_${System.currentTimeMillis()}",
                                dateIso = LocalDate.now().toString(),
                                odometerKm = odo,
                                liters = liters,
                                totalCost = cost,
                                note = noteText,
                            )
                            entries = entries + item
                            store.save(entries)
                            odoText = ""
                            litersText = ""
                            costText = ""
                            noteText = ""
                            say(context.getString(R.string.enh_saved))
                        }
                    }) { Text(stringResource(R.string.tier_add)) }
                    TextButton(onClick = {
                        copyTextPlain(context, "REau fuel CSV", FuelCostTracker.toCsv(entries))
                        say(context.getString(R.string.enh_copied))
                    }) { Text(stringResource(R.string.tier_export_csv)) }
                }
                HorizontalDivider()
                for (entry in entries.reversed()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s · %.0f km · %.1f L",
                                    entry.dateIso,
                                    entry.odometerKm,
                                    entry.liters,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = String.format(Locale.US, "%.0f %s", entry.totalCost, entry.note).trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            entries = entries.filterNot { it.id == entry.id }
                            store.save(entries)
                        }) { Text(stringResource(R.string.enh_delete)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun RideHistoryDialog(s: REauSettings, say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RideHistoryStore.open(context) }
    val profile = remember { RiderProfileStore.open(context).load() }
    var rides by remember { mutableStateOf(store.load()) }
    var titleText by remember { mutableStateOf("") }
    var distText by remember { mutableStateOf("") }
    var durText by remember { mutableStateOf("") }
    var elevText by remember { mutableStateOf("") }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_rides_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_rides_sub), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tier_ride_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = distText,
                        onValueChange = { distText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text("km") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = durText,
                        onValueChange = { durText = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("min") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = elevText,
                        onValueChange = { elevText = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("m") },
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(onClick = {
                    val dist = distText.toDoubleOrNull() ?: 0.0
                    val dur = durText.toIntOrNull() ?: 0
                    val elev = elevText.toIntOrNull() ?: 0
                    if (titleText.isNotBlank() && dist > 0.0) {
                        val avg = if (dur > 0) dist / (dur / 60.0) else 0.0
                        val ride = RideHistory.Ride(
                            id = "r_${System.currentTimeMillis()}",
                            title = titleText.trim(),
                            dateIso = LocalDate.now().toString(),
                            distanceKm = dist,
                            durationMin = dur,
                            avgSpeedKmh = avg,
                            maxSpeedKmh = avg * 1.25,
                            elevationGainM = elev,
                        )
                        rides = rides + ride
                        store.save(rides)
                        titleText = ""
                        distText = ""
                        durText = ""
                        elevText = ""
                        say(context.getString(R.string.enh_saved))
                    }
                }) { Text(stringResource(R.string.tier_add)) }
                HorizontalDivider()
                for (ride in rides.reversed()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(ride.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = String.format(
                                Locale.US,
                                "%s · %.1f km · %d min · %d m",
                                ride.dateIso,
                                ride.distanceKm,
                                ride.durationMin,
                                ride.elevationGainM,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                val bmp = TelemetryOverlayRenderer.renderRideCard(ride, s.riderName, profile.bikeModel)
                                shareBitmapPng(context, bmp, "ride_card_${ride.id}.png", ride.title)
                            }) { Text(stringResource(R.string.tier_share_card)) }
                            TextButton(onClick = {
                                rides = rides.filterNot { it.id == ride.id }
                                store.save(rides)
                            }) { Text(stringResource(R.string.enh_delete)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun CrashSafetyDialog(
    s: REauSettings,
    onChange: (REauSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val profile = remember { RiderProfileStore.open(context).load() }
    var testingAlarm by remember { mutableStateOf(false) }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_crash_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_crash_disclaimer), style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.tier_crash_enable), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = s.crashDetection, onCheckedChange = { onChange(s.copy(crashDetection = it)) })
                }
                Text(
                    text = if (profile.emergencyPhone.isNotBlank()) {
                        stringResource(R.string.tier_ice_ready, profile.emergencyName.ifBlank { profile.emergencyPhone })
                    } else {
                        stringResource(R.string.tier_ice_missing)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (profile.emergencyPhone.isNotBlank()) COLOR_OK else COLOR_WARN,
                )
                TextButton(onClick = { testingAlarm = true }) {
                    Text(stringResource(R.string.tier_crash_test))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )

    if (testingAlarm) {
        CrashCountdownDialog(
            iceName = profile.emergencyName,
            icePhone = profile.emergencyPhone,
            onDismiss = { testingAlarm = false },
        )
    }
}

@Composable
internal fun CrashCountdownDialog(iceName: String, icePhone: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var remaining by remember { mutableIntStateOf(CrashDetector.DEFAULT_COUNTDOWN_SEC) }
    LaunchedEffect(Unit) {
        vibratePulse(context)
        while (remaining > 0) {
            delay(1_000L)
            remaining -= 1
            if (remaining % 5 == 0 && remaining > 0) vibratePulse(context)
        }
    }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_alarm_title), color = COLOR_DANGER) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (remaining > 0) {
                        stringResource(R.string.tier_alarm_countdown, remaining)
                    } else {
                        stringResource(R.string.tier_alarm_expired)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (icePhone.isNotBlank()) {
                    Text(iceName.ifBlank { icePhone }, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, "tel:$icePhone".toUri())
                            runCatching { context.startActivity(dial) }
                        }) { Text(stringResource(R.string.tier_call_ice)) }
                        TextButton(onClick = {
                            val sms = Intent(Intent.ACTION_SENDTO, "smsto:$icePhone".toUri()).apply {
                                putExtra("sms_body", context.getString(R.string.tier_sos_sms_body))
                            }
                            runCatching { context.startActivity(sms) }
                        }) { Text(stringResource(R.string.tier_sms_ice)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.tier_im_ok)) }
        },
    )
}

@Composable
internal fun RainAlertsDialog(
    s: REauSettings,
    onChange: (REauSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val snapshot by WeatherKeeper.snapshot.collectAsStateWithLifecycle()
    val alert = remember(snapshot) { evaluateCurrentRain(snapshot) }
    val statusText = when (alert?.level) {
        RainSoonChecker.Level.DRY -> stringResource(R.string.tier_rain_dry)
        RainSoonChecker.Level.LIGHT_SOON -> stringResource(R.string.tier_rain_light, alert.inMinutes ?: 0)
        RainSoonChecker.Level.HEAVY_SOON -> stringResource(R.string.tier_rain_heavy, alert.inMinutes ?: 0)
        RainSoonChecker.Level.RAINING_NOW -> stringResource(R.string.tier_rain_now)
        null -> stringResource(R.string.tier_rain_no_data)
    }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_rain_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_rain_sub), style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.tier_rain_title), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = s.rainAlerts, onCheckedChange = { onChange(s.copy(rainAlerts = it)) })
                }
                Text(statusText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun TelemetryOverlayDialog(s: REauSettings, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val profile = remember { RiderProfileStore.open(context).load() }
    var style by remember { mutableStateOf(TelemetryOverlayRenderer.Style.RALLY) }
    var speedText by remember { mutableStateOf("68") }
    var altText by remember { mutableStateOf("1420") }
    var headText by remember { mutableStateOf("275") }
    var distText by remember { mutableStateOf("124.5") }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_hud_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_hud_sub), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (candidate in TelemetryOverlayRenderer.Style.entries) {
                        val selected = candidate == style
                        Text(
                            text = candidate.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .clickable { style = candidate }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("km/h") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = altText,
                        onValueChange = { altText = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("m") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = headText,
                        onValueChange = { headText = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("deg") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = distText,
                        onValueChange = { distText = it },
                        singleLine = true,
                        label = { Text("km") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val sample = TelemetryOverlayRenderer.HudSample(
                    speedKmh = speedText.toIntOrNull() ?: 0,
                    altitudeM = altText.toIntOrNull() ?: 0,
                    headingDeg = (headText.toIntOrNull() ?: 0).coerceIn(0, 359),
                    distanceKm = distText.toDoubleOrNull() ?: 0.0,
                    bikeLabel = profile.bikeModel,
                    riderName = s.riderName,
                )
                val bmp = TelemetryOverlayRenderer.renderHudOverlay(sample, style)
                shareBitmapPng(context, bmp, "reau_hud_${style.name.lowercase(Locale.US)}.png", "REau HUD")
            }) { Text(stringResource(R.string.tier_export_png)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
internal fun SharedPlacesDialog(say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SharedPlacesStore.open(context) }
    var places by remember { mutableStateOf(store.load()) }
    var paste by remember { mutableStateOf("") }

    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tier_places_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tier_places_sub), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = paste,
                    onValueChange = { paste = it },
                    label = { Text(stringResource(R.string.tier_place_hint)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = {
                    val dest = SharedPlaceParser.parse(paste, "p_${System.currentTimeMillis()}", LocalDate.now().toString())
                    if (dest != null) {
                        store.add(dest)
                        places = store.load()
                        paste = ""
                        say(context.getString(R.string.tier_place_saved))
                    }
                }) { Text(stringResource(R.string.tier_add)) }
                HorizontalDivider()
                if (places.isEmpty()) {
                    Text(stringResource(R.string.tier_places_empty), style = MaterialTheme.typography.bodySmall)
                }
                for (place in places.reversed()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(place.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = place.targetUri,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                val view = Intent(Intent.ACTION_VIEW, place.targetUri.toUri())
                                runCatching { context.startActivity(view) }
                            }) { Text(stringResource(R.string.tier_open_maps)) }
                            TextButton(onClick = {
                                copyTextPlain(context, "REau destination", place.targetUri)
                                say(context.getString(R.string.enh_copied))
                            }) { Text(stringResource(R.string.tier_copy)) }
                            TextButton(onClick = {
                                store.remove(place.id)
                                places = store.load()
                            }) { Text(stringResource(R.string.enh_delete)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.small,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun evaluateCurrentRain(snapshot: WeatherKeeper.Snapshot?): RainSoonChecker.Alert? {
    val forecast = snapshot?.forecast ?: return null
    val nowIso = forecast.current?.timeIso
    val nowTime = runCatching { if (nowIso != null) LocalDateTime.parse(nowIso) else null }.getOrNull() ?: return null
    val slots = forecast.hourly.mapNotNull { h ->
        val t = runCatching { LocalDateTime.parse(h.timeIso) }.getOrNull() ?: return@mapNotNull null
        val mins = Duration.between(nowTime, t).toMinutes().toInt()
        if (mins < 0 || mins > 180) null else RainSoonChecker.HourSlot(
            minutesFromNow = mins,
            probabilityPct = h.precipitationProbabilityPercent ?: 0,
            precipMmPerHour = h.precipitationMm ?: 0.0,
        )
    }
    return if (slots.isEmpty()) null else RainSoonChecker.evaluate(slots)
}

private fun shareBitmapPng(context: Context, bitmap: Bitmap, filename: String, title: String) {
    runCatching {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, filename)
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, title))
    }.onFailure {
        Toast.makeText(context, it.message ?: "Share failed", Toast.LENGTH_SHORT).show()
    }
}

private fun launchPackageOrStore(context: Context, pkg: String) {
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
    if (launch != null) {
        runCatching { context.startActivity(launch) }
    } else {
        val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$pkg".toUri())
        runCatching { context.startActivity(web) }
    }
}

private fun vibratePulse(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

private fun copyTextPlain(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
