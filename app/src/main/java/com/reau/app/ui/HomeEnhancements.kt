package com.reau.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.service.AaLinkState
import com.reau.app.settings.RiderGreeting
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.components.StatusKind
import com.reau.app.ui.components.accentTint
import com.reau.app.ui.components.color
import com.reau.app.ui.components.hairline
import java.util.Calendar

/**
 * Optional personalized welcome banner shown on the main screen when [MainUiState.welcomeRider] is enabled.
 */
@Composable
internal fun WelcomeRiderCard(riderName: String, pod: Boolean) {
    val name = RiderGreeting.displayNameOrNull(riderName)
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val title = when (RiderGreeting.partOfDay(hour)) {
        RiderGreeting.PartOfDay.MORNING ->
            if (name != null) stringResource(R.string.welcome_rider_morning_named, name)
            else stringResource(R.string.welcome_rider_morning)
        RiderGreeting.PartOfDay.AFTERNOON ->
            if (name != null) stringResource(R.string.welcome_rider_afternoon_named, name)
            else stringResource(R.string.welcome_rider_afternoon)
        RiderGreeting.PartOfDay.EVENING ->
            if (name != null) stringResource(R.string.welcome_rider_evening_named, name)
            else stringResource(R.string.welcome_rider_evening)
    }
    val sub = stringResource(if (pod) R.string.welcome_rider_sub_pod else R.string.welcome_rider_sub_dash)
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, hairline(0.18f), shape).padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("welcome_rider_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MsIcon(R.drawable.ic_ms_two_wheeler, 24.dp, accentTint())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Collapsible pre-ride readiness checklist powered by [PreRideCheck].
 */
@Composable
internal fun PreRideChecklistCard(state: MainUiState, pod: Boolean) {
    val snapshot = PreRideCheck.Snapshot(
        tripperPod = pod,
        headUnitServerRunning = state.projection.androidAuto != AaLinkState.SERVER_OFF && !state.aaUpdatedServerOff,
        batteryOptimizationIgnored = state.battery.exempt,
        locationPermissionGranted = !state.locationOff,
        bluetoothEnabled = !state.podBluetoothOff,
        batteryPercent = state.batteryPercent ?: 100,
        charging = state.batteryCharging,
        vpnActive = state.vpnHoldsREau,
        competingDashAppInstalled = false,
        helmetConnected = state.helmetConnected,
    )
    val items = PreRideCheck.evaluate(snapshot)
    val ready = PreRideCheck.isReadyToRide(items)
    val issueCount = items.count { it.status != PreRideCheck.Status.READY }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.large
    val badgeColor = if (ready && issueCount == 0) StatusKind.OK.color() else StatusKind.CONNECTING.color()
    Column(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, hairline(0.18f), shape).testTag("pre_ride_card"),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MsIcon(
                if (ready) R.drawable.ic_ms_check_circle else R.drawable.ic_ms_battery_alert,
                20.dp, badgeColor,
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.preride_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (issueCount == 0) stringResource(R.string.preride_all_ready)
                    else stringResource(R.string.preride_issues_count, issueCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MsIcon(
                if (expanded) R.drawable.ic_ms_expand_less else R.drawable.ic_ms_expand_more,
                20.dp, MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (item in items) {
                    val itemIcon = when (item.status) {
                        PreRideCheck.Status.READY -> R.drawable.ic_ms_check_circle
                        PreRideCheck.Status.WARN -> R.drawable.ic_ms_info
                        PreRideCheck.Status.ACTION_REQUIRED -> R.drawable.ic_ms_error
                    }
                    val itemTint = when (item.status) {
                        PreRideCheck.Status.READY -> StatusKind.OK.color()
                        PreRideCheck.Status.WARN -> StatusKind.CONNECTING.color()
                        PreRideCheck.Status.ACTION_REQUIRED -> StatusKind.ERROR.color()
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MsIcon(itemIcon, 16.dp, itemTint)
                        Text(
                            stringResource(preRideLabel(item.id)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

private fun preRideLabel(id: PreRideCheck.ItemId): Int = when (id) {
    PreRideCheck.ItemId.HEAD_UNIT_SERVER -> R.string.preride_server
    PreRideCheck.ItemId.BATTERY_OPTIMIZATION -> R.string.preride_battery_opt
    PreRideCheck.ItemId.LOCATION_PERMISSION -> R.string.preride_location
    PreRideCheck.ItemId.BLUETOOTH_ENABLED -> R.string.preride_bluetooth
    PreRideCheck.ItemId.PHONE_BATTERY -> R.string.preride_phone_battery
    PreRideCheck.ItemId.VPN_ACTIVE -> R.string.preride_vpn
    PreRideCheck.ItemId.COMPETING_DASH_APP -> R.string.preride_competing
    PreRideCheck.ItemId.HELMET_HEADSET -> R.string.preride_helmet
}
