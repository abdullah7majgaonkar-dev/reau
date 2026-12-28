@file:Suppress("TooManyFunctions", "LongMethod", "CyclomaticComplexMethod")

package com.reau.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.data.MaintenanceReminders
import com.reau.app.pod.PodRetryPolicy
import com.reau.app.service.AutomationContract
import com.reau.app.settings.AppAccentColor
import com.reau.app.settings.BikeProfiles
import com.reau.app.settings.MediaTekCompatPreset
import com.reau.app.settings.MediaTekPhone
import com.reau.app.settings.PerAppFit
import com.reau.app.settings.REauSettings
import com.reau.app.settings.RiderGreeting
import com.reau.app.settings.SemicircleMode
import com.reau.app.settings.SettingsBackup
import com.reau.app.ui.components.NavRow
import com.reau.app.ui.components.PickerRow
import com.reau.app.ui.components.SettingsGroup
import com.reau.app.ui.components.SwitchRow
import com.reau.app.update.ReleaseChecksum
import com.reau.app.video.TouringTelemetry
import java.util.Locale

/**
 * Rider profile group on [SettingsScreen]: local display name, optional welcome greeting toggle,
 * app accent color selector, and curved bike display mode picker.
 */
@Composable
internal fun RiderWelcomeGroup(s: REauSettings, change: (REauSettings) -> Unit) {
    val context = LocalContext.current
    val sayToast: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    var editingName by rememberSaveable { mutableStateOf(false) }
    var pickingColor by rememberSaveable { mutableStateOf(false) }
    var pickingSemicircle by rememberSaveable { mutableStateOf(false) }
    var showGreetingStyle by rememberSaveable { mutableStateOf(false) }
    var showQuiet by rememberSaveable { mutableStateOf(false) }
    var showHeadset by rememberSaveable { mutableStateOf(false) }
    var searchTarget by remember { mutableStateOf<SettingsSearch.Target?>(null) }
    val currentName = RiderGreeting.displayNameOrNull(s.riderName)
    val headsetSummary = remember { readHeadsetSummary(context) }

    Column(Modifier.fillMaxWidth()) {
        SettingsSearchBar(onSelect = { target ->
            when (target) {
                SettingsSearch.Target.RIDER_NAME -> editingName = true
                SettingsSearch.Target.APP_COLOR -> pickingColor = true
                SettingsSearch.Target.SEMICIRCLE_MODE -> pickingSemicircle = true
                SettingsSearch.Target.DASH_STYLE, SettingsSearch.Target.GREETING -> showGreetingStyle = true
                SettingsSearch.Target.QUIET_RIDING -> showQuiet = true
                SettingsSearch.Target.HEADSET_BATTERY -> showHeadset = true
                else -> searchTarget = target
            }
        })
        SettingsGroup(
            R.drawable.ic_ms_two_wheeler,
            stringResource(R.string.group_rider),
            listOf(
                {
                    PickerRow(
                        stringResource(R.string.rider_name_title),
                        currentName ?: stringResource(R.string.rider_name_empty),
                        { editingName = true },
                        "rider_name",
                        sub = stringResource(R.string.rider_name_sub),
                        now = true,
                    )
                },
                {
                    SwitchRow(
                        stringResource(R.string.welcome_rider_title),
                        s.welcomeRider,
                        { change(s.copy(welcomeRider = it)) },
                        "welcome_rider",
                        sub = stringResource(R.string.welcome_rider_sub),
                        now = true,
                    )
                },
                {
                    PickerRow(
                        stringResource(R.string.accent_color_title),
                        stringResource(accentLabelRes(s.accentColor)),
                        { pickingColor = true },
                        "accent_color",
                        sub = stringResource(R.string.accent_color_sub),
                        now = true,
                    )
                },
                {
                    PickerRow(
                        stringResource(R.string.semicircle_display_title),
                        stringResource(semicircleLabelRes(s.semicircleMode)),
                        { pickingSemicircle = true },
                        "semicircle_mode",
                        sub = stringResource(R.string.semicircle_display_sub),
                        now = true,
                    )
                },
                {
                    PickerRow(
                        stringResource(R.string.tier_greeting_title),
                        "${s.greetingDurationSec}s",
                        { showGreetingStyle = true },
                        "greeting_dash_style",
                        sub = stringResource(R.string.tier_greeting_sub),
                        now = true,
                    )
                },
                {
                    PickerRow(
                        stringResource(R.string.tier_quiet_title),
                        stringResource(if (s.quietRiding) R.string.enh_on else R.string.tier_off),
                        { showQuiet = true },
                        "quiet_riding",
                        sub = stringResource(R.string.tier_quiet_sub),
                        now = true,
                    )
                },
                {
                    PickerRow(
                        stringResource(R.string.tier_headset_title),
                        headsetSummary,
                        { showHeadset = true },
                        "headset_battery",
                        sub = stringResource(R.string.tier_headset_sub),
                        now = true,
                    )
                },
            ),
            tag = "group_rider",
        )
    }
    if (editingName) {
        RiderNameDialog(
            initial = s.riderName,
            onDismiss = { editingName = false },
            onSave = {
                editingName = false
                change(s.copy(riderName = RiderGreeting.sanitizeName(it)))
            },
        )
    }
    if (pickingColor) {
        AccentColorDialog(
            selected = s.accentColor,
            onSelect = { color ->
                change(s.copy(accentColor = color))
                pickingColor = false
            },
            onDismiss = { pickingColor = false },
        )
    }
    if (pickingSemicircle) {
        SemicircleModeDialog(
            selected = s.semicircleMode,
            onSelect = { mode ->
                change(s.copy(semicircleMode = mode))
                pickingSemicircle = false
            },
            onDismiss = { pickingSemicircle = false },
        )
    }
    if (showGreetingStyle) {
        GreetingAndDashStyleDialog(s, change) { showGreetingStyle = false }
    }
    if (showQuiet) {
        QuietRidingDialog(s, change) { showQuiet = false }
    }
    if (showHeadset) {
        HeadsetBatteryDialog { showHeadset = false }
    }
    when (searchTarget) {
        SettingsSearch.Target.RIDER_PROFILE -> RiderProfileDialog(sayToast) { searchTarget = null }
        SettingsSearch.Target.FUEL_COST -> FuelCostDialog(sayToast) { searchTarget = null }
        SettingsSearch.Target.RIDE_HISTORY -> RideHistoryDialog(s, sayToast) { searchTarget = null }
        SettingsSearch.Target.CRASH_DETECTION -> CrashSafetyDialog(s, change) { searchTarget = null }
        SettingsSearch.Target.RAIN_ALERT -> RainAlertsDialog(s, change) { searchTarget = null }
        SettingsSearch.Target.TELEMETRY_OVERLAY -> TelemetryOverlayDialog(s) { searchTarget = null }
        SettingsSearch.Target.SHARED_PLACES -> SharedPlacesDialog(sayToast) { searchTarget = null }
        else -> Unit
    }
}

private fun semicircleLabelRes(mode: SemicircleMode): Int = when (mode) {
    SemicircleMode.OFF -> R.string.semicircle_mode_off
    SemicircleMode.OPTIMIZED -> R.string.semicircle_mode_optimized
    SemicircleMode.WIDE -> R.string.semicircle_mode_wide
    SemicircleMode.FULL_DOME -> R.string.semicircle_mode_full
}

private fun semicircleSubRes(mode: SemicircleMode): Int = when (mode) {
    SemicircleMode.OFF -> R.string.semicircle_mode_off_sub
    SemicircleMode.OPTIMIZED -> R.string.semicircle_mode_optimized_sub
    SemicircleMode.WIDE -> R.string.semicircle_mode_wide_sub
    SemicircleMode.FULL_DOME -> R.string.semicircle_mode_full_sub
}

@Composable
private fun SemicircleModeDialog(
    selected: SemicircleMode,
    onSelect: (SemicircleMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.semicircle_display_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (mode in SemicircleMode.entries) {
                    val isSelected = mode == selected
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.small,
                            )
                            .clickable { onSelect(mode) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(semicircleLabelRes(mode)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(semicircleSubRes(mode)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) }
        },
    )
}

private fun accentLabelRes(color: AppAccentColor): Int = when (color) {
    AppAccentColor.GOLD -> R.string.accent_gold
    AppAccentColor.BLUE -> R.string.accent_blue
    AppAccentColor.EMERALD -> R.string.accent_emerald
    AppAccentColor.CRIMSON -> R.string.accent_crimson
    AppAccentColor.COPPER -> R.string.accent_copper
    AppAccentColor.TEAL -> R.string.accent_teal
    AppAccentColor.VIOLET -> R.string.accent_violet
}

@Composable
private fun AccentColorDialog(
    selected: AppAccentColor,
    onSelect: (AppAccentColor) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.accent_color_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (accent in AppAccentColor.entries) {
                    val isSelected = accent == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color(accent.primaryArgb) else MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.small,
                            )
                            .clickable { onSelect(accent) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(accent.primaryArgb))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape),
                        )
                        Text(
                            text = stringResource(accentLabelRes(accent)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) }
        },
    )
}

@Composable
private fun RiderNameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft by remember { mutableStateOf(initial) }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rider_name_title)) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= RiderGreeting.MAX_NAME_LEN) draft = it },
                singleLine = true,
                label = { Text(stringResource(R.string.rider_name_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text(stringResource(R.string.enh_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_cancel)) }
        },
    )
}

/**
 * Tools & touring group on [SettingsScreen] wiring bike profiles, MediaTek compatibility preset,
 * credential-free settings backup/restore, per-app fit, maintenance reminders, release checksum
 * verification, touring telemetry, Tripper Pod retry info, widget preview, and automation contract.
 */
@Composable
internal fun EnhancementsToolsGroup(s: REauSettings, change: (REauSettings) -> Unit, say: (String) -> Unit, pod: Boolean) {
    val context = LocalContext.current
    val isMediaTek = remember { MediaTekPhone.current }
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    var showBackup by rememberSaveable { mutableStateOf(false) }
    var showPerAppFit by rememberSaveable { mutableStateOf(false) }
    var showReminders by rememberSaveable { mutableStateOf(false) }
    var showChecksum by rememberSaveable { mutableStateOf(false) }
    var showTouring by rememberSaveable { mutableStateOf(false) }
    var showAutomation by rememberSaveable { mutableStateOf(false) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showFuel by rememberSaveable { mutableStateOf(false) }
    var showRides by rememberSaveable { mutableStateOf(false) }
    var showCrash by rememberSaveable { mutableStateOf(false) }
    var showRain by rememberSaveable { mutableStateOf(false) }
    var showHud by rememberSaveable { mutableStateOf(false) }
    var showPlaces by rememberSaveable { mutableStateOf(false) }

    val mtApplied = MediaTekCompatPreset.isApplied(s)
    val mtSub = when {
        mtApplied -> stringResource(R.string.enh_mtk_applied)
        isMediaTek -> stringResource(R.string.enh_mtk_detected)
        else -> stringResource(R.string.enh_mtk_sub)
    }

    SettingsGroup(
        R.drawable.ic_ms_tune,
        stringResource(R.string.group_enhancements),
        listOf(
            {
                NavRow(
                    stringResource(R.string.tier_profile_title),
                    { showProfile = true },
                    "tier_rider_profile",
                    sub = stringResource(R.string.tier_profile_sub),
                    icon = R.drawable.ic_ms_description,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_fuel_title),
                    { showFuel = true },
                    "tier_fuel_cost",
                    sub = stringResource(R.string.tier_fuel_sub),
                    icon = R.drawable.ic_ms_local_gas_station,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_rides_title),
                    { showRides = true },
                    "tier_ride_history",
                    sub = stringResource(R.string.tier_rides_sub),
                    icon = R.drawable.ic_ms_speed,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_crash_title),
                    { showCrash = true },
                    "tier_crash_safety",
                    sub = stringResource(R.string.tier_crash_sub),
                    icon = R.drawable.ic_ms_shield,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_rain_title),
                    { showRain = true },
                    "tier_rain_alerts",
                    sub = stringResource(R.string.tier_rain_sub),
                    icon = R.drawable.ic_ms_weather,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_hud_title),
                    { showHud = true },
                    "tier_hud_overlay",
                    sub = stringResource(R.string.tier_hud_sub),
                    icon = R.drawable.ic_ms_image,
                )
            },
            {
                NavRow(
                    stringResource(R.string.tier_places_title),
                    { showPlaces = true },
                    "tier_shared_places",
                    sub = stringResource(R.string.tier_places_sub),
                    icon = R.drawable.ic_ms_map,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_profiles_title),
                    { showProfiles = true },
                    "enh_profiles",
                    sub = stringResource(R.string.enh_profiles_sub),
                    icon = R.drawable.ic_ms_two_wheeler,
                )
            },
            {
                PickerRow(
                    stringResource(R.string.enh_mtk_title),
                    stringResource(if (mtApplied) R.string.enh_on else R.string.enh_apply),
                    {
                        if (!mtApplied) {
                            change(MediaTekCompatPreset.apply(s))
                            say(context.getString(R.string.enh_mtk_done))
                        }
                    },
                    "enh_mtk_preset",
                    sub = mtSub,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_backup_title),
                    { showBackup = true },
                    "enh_backup",
                    sub = stringResource(R.string.enh_backup_sub),
                    icon = R.drawable.ic_ms_share,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_per_app_title),
                    { showPerAppFit = true },
                    "enh_per_app_fit",
                    sub = stringResource(R.string.enh_per_app_sub),
                    icon = R.drawable.ic_ms_crop,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_reminders_title),
                    { showReminders = true },
                    "enh_reminders",
                    sub = stringResource(R.string.enh_reminders_sub),
                    icon = R.drawable.ic_ms_local_gas_station,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_checksum_title),
                    { showChecksum = true },
                    "enh_checksum",
                    sub = stringResource(R.string.enh_checksum_sub),
                    icon = R.drawable.ic_ms_shield,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_touring_title),
                    { showTouring = true },
                    "enh_touring",
                    sub = stringResource(R.string.enh_touring_sub),
                    icon = R.drawable.ic_ms_map,
                )
            },
            {
                NavRow(
                    stringResource(R.string.enh_automation_title),
                    { showAutomation = true },
                    "enh_automation",
                    sub = stringResource(R.string.enh_automation_sub),
                    icon = R.drawable.ic_ms_sync,
                )
            },
        ),
        tag = "group_enhancements",
    )

    if (showProfile) RiderProfileDialog(say) { showProfile = false }
    if (showFuel) FuelCostDialog(say) { showFuel = false }
    if (showRides) RideHistoryDialog(s, say) { showRides = false }
    if (showCrash) CrashSafetyDialog(s, change) { showCrash = false }
    if (showRain) RainAlertsDialog(s, change) { showRain = false }
    if (showHud) TelemetryOverlayDialog(s) { showHud = false }
    if (showPlaces) SharedPlacesDialog(say) { showPlaces = false }
    if (showProfiles) BikeProfilesDialog(s, change, say) { showProfiles = false }
    if (showBackup) SettingsBackupDialog(context, s, change, say) { showBackup = false }
    if (showPerAppFit) PerAppFitDialog(s, say) { showPerAppFit = false }
    if (showReminders) MaintenanceRemindersDialog { showReminders = false }
    if (showChecksum) ReleaseChecksumDialog { showChecksum = false }
    if (showTouring) TouringInfoDialog(pod) { showTouring = false }
    if (showAutomation) AutomationDialog(context, pod) { showAutomation = false }
}

@Composable
private fun BikeProfilesDialog(s: REauSettings, change: (REauSettings) -> Unit, say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val persisted = remember { com.reau.app.settings.BikeProfilesStore.open(context) }
    val store = remember { persisted.load() }
    var name by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    val profiles = remember(version) { store.list() }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_profiles_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= BikeProfiles.MAX_NAME_LEN) name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.enh_profile_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = {
                    val id = name.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    if (store.capture(id, name, s)) {
                        persisted.save(store)
                        name = ""
                        version++
                        say(context.getString(R.string.enh_saved))
                    }
                }) { Text(stringResource(R.string.enh_profile_save_current)) }
                for (p in profiles) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            store.activate(p.id, s)?.let {
                                persisted.save(store)
                                change(it)
                            }
                            say(p.name)
                            onDismiss()
                        }) { Text(p.name) }
                        TextButton(onClick = {
                            store.remove(p.id)
                            persisted.save(store)
                            version++
                        }) { Text(stringResource(R.string.enh_delete)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun SettingsBackupDialog(
    context: Context,
    s: REauSettings,
    change: (REauSettings) -> Unit,
    say: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var paste by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_backup_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.enh_backup_note), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    val json = SettingsBackup.exportJson(s)
                    copyText(context, "REau settings", json)
                    say(context.getString(R.string.enh_copied))
                }) { Text(stringResource(R.string.enh_backup_export)) }
                OutlinedTextField(
                    value = paste,
                    onValueChange = { paste = it },
                    label = { Text(stringResource(R.string.enh_backup_import_hint)) },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (val res = SettingsBackup.importJson(paste, s)) {
                    is SettingsBackup.ImportResult.Ok -> {
                        change(res.settings)
                        status = context.getString(R.string.enh_backup_imported, res.ignoredKeys.size)
                    }
                    is SettingsBackup.ImportResult.Failed -> status = res.reason
                }
            }) { Text(stringResource(R.string.enh_backup_import)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun PerAppFitDialog(s: REauSettings, say: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val persisted = remember { com.reau.app.settings.PerAppFitStore.open(context) }
    val store = remember { persisted.load() }
    var version by remember { mutableStateOf(0) }
    val apps = listOf("com.waze" to "Waze", "com.google.android.apps.maps" to "Google Maps", "app.organicmaps" to "Organic Maps", "net.osmand" to "OsmAnd")
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_per_app_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.enh_per_app_note), style = MaterialTheme.typography.bodySmall)
                for ((pkg, label) in apps) {
                    val savedFit = remember(version) { store.resolve(pkg, s.navFit) }
                    TextButton(onClick = {
                        store.put(pkg, s.navFit)
                        persisted.save(store)
                        version++
                        say(context.getString(R.string.enh_saved) + ": $label")
                    }) { Text("$label (${savedFit.cropPercent}%)") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun MaintenanceRemindersDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val persisted = remember { com.reau.app.data.MaintenanceRemindersStore.open(context) }
    var reminders by remember { mutableStateOf(persisted.load(System.currentTimeMillis())) }
    var odometer by remember { mutableDoubleStateOf(persisted.loadOdometerKm()) }
    val statuses = MaintenanceReminders.evaluate(reminders, odometer, System.currentTimeMillis())
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_reminders_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (st in statuses) {
                    val info = st.remainingKm?.let { "${it.toInt()} km" } ?: st.remainingMinutes?.let { "$it min" }.orEmpty()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${st.reminder.label} · $info", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = {
                            reminders = reminders.map {
                                if (it.id == st.reminder.id) MaintenanceReminders.markDone(it, odometer, System.currentTimeMillis()) else it
                            }
                            persisted.save(reminders)
                        }) { Text(stringResource(R.string.enh_done)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun ReleaseChecksumDialog(onDismiss: () -> Unit) {
    var sumsText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_checksum_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = sumsText,
                    onValueChange = { sumsText = it },
                    label = { Text(stringResource(R.string.enh_checksum_hint)) },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (result.isNotEmpty()) Text(result, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = ReleaseChecksum.parseSums(sumsText)
                val hash = parsed["REau.apk"] ?: parsed.values.firstOrNull()
                result = if (hash != null) ReleaseChecksum.formatGrouped(hash) else "No valid SHA-256 found"
            }) { Text(stringResource(R.string.enh_verify)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun TouringInfoDialog(pod: Boolean, onDismiss: () -> Unit) {
    val widget = WidgetState.build(WidgetState.ConnectionState.OFF, tripperPod = pod, profileName = null, batteryPercent = null)
    val podRetryMinutes = PodRetryPolicy.DEFAULT_INITIAL_WINDOW_MS / 60_000L
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_touring_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.enh_touring_note), style = MaterialTheme.typography.bodySmall)
                Text("Compass: ${TouringTelemetry.compassOf(0f)} · Alt: ${TouringTelemetry.formatAltitude(0.0)}", style = MaterialTheme.typography.bodySmall)
                Text("Widget: ${widget.statusSummary}", style = MaterialTheme.typography.bodySmall)
                Text("Pod retry window: ${podRetryMinutes} min", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

@Composable
private fun AutomationDialog(context: Context, pod: Boolean, onDismiss: () -> Unit) {
    val actions = listOf(
        AutomationContract.ACTION_START,
        AutomationContract.ACTION_STOP,
        AutomationContract.ACTION_LOCK_SCREEN,
        AutomationContract.ACTION_CYCLE_JOYSTICK_PROFILE,
        AutomationContract.ACTION_TOGGLE_INFO_RING,
        AutomationContract.ACTION_RETRY_PANEL,
        AutomationContract.ACTION_SPEAK_STATUS,
    )
    AlertDialog(
        modifier = Modifier.countsAsTouch(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enh_automation_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.enh_automation_note), style = MaterialTheme.typography.bodySmall)
                Text(if (pod) "Panel: Tripper Pod" else "Panel: Tripper Dash", style = MaterialTheme.typography.bodySmall)
                for (a in actions) {
                    TextButton(onClick = {
                        copyText(context, "REau action", a)
                        Toast.makeText(context, context.getString(R.string.enh_copied), Toast.LENGTH_SHORT).show()
                    }) { Text(a, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.enh_close)) } },
    )
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
