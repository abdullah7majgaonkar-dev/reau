package com.reau.app.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import com.reau.app.MainActivity
import com.reau.app.R
import com.reau.app.service.AutomationContract
import com.reau.app.service.AutomationReceiver
import com.reau.app.service.Phase
import com.reau.app.service.ProjectionService
import com.reau.app.service.QuickStart
import com.reau.app.settings.BikeProfilesStore
import com.reau.app.settings.SettingsStore

/**
 * Compact Android Home Screen widget showing REau connection state, active bike profile,
 * battery percentage, and a one-tap Start/Stop action backed by [WidgetState].
 */
class REauWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    private fun buildViews(context: Context): RemoteViews {
        val settings = SettingsStore.open(context).load()
        val profileName = BikeProfilesStore.open(context).load().active()?.name
        val phase = ProjectionService.projection.value.phase
        val connState = when (phase) {
            Phase.STOPPED -> WidgetState.ConnectionState.OFF
            Phase.PREPARING -> WidgetState.ConnectionState.CONNECTING
            Phase.RUNNING -> WidgetState.ConnectionState.CONNECTED
        }
        val batteryPct = readBatteryPercent(context)
        val model = WidgetState.build(connState, settings.tripperPodInUse(), profileName, batteryPct)
        val views = RemoteViews(context.packageName, R.layout.widget_reau)
        val meta = listOfNotNull(model.profileName, model.batteryPercent?.let { "$it%" }).joinToString(" · ")
        views.setTextViewText(R.id.widget_title, context.getString(R.string.app_label))
        views.setTextViewText(R.id.widget_status, if (meta.isNotEmpty()) "${model.statusSummary} · $meta" else model.statusSummary)
        views.setTextViewText(
            R.id.widget_action,
            if (model.primaryAction == AutomationContract.Command.STOP) context.getString(R.string.widget_stop) else context.getString(R.string.widget_start),
        )
        val openPending = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val actionPending = if (model.primaryAction == AutomationContract.Command.STOP) {
            PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, AutomationReceiver::class.java).setAction(AutomationContract.ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            PendingIntent.getActivity(
                context,
                2,
                QuickStart.intent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_action, actionPending)
        return views
    }

    private fun readBatteryPercent(context: Context): Int? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) (level * 100) / scale else null
    }
}
