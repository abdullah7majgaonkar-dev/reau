package com.reau.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reau.app.MainActivity
import com.reau.app.aa.CustomJoystickEditor
import com.reau.app.data.RideDiagnostics
import com.reau.app.settings.SettingsStore

/**
 * Internal (non-exported) broadcast receiver dispatching [AutomationContract] actions safely.
 * Kept `android:exported="false"` in `AndroidManifest.xml` so external apps cannot silently launch
 * microphone or location foreground services without explicit user consent.
 */
class AutomationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val cmd = AutomationContract.parseAction(intent.action) ?: return
        RideDiagnostics.log("automation", "received command=${cmd.name}")
        when (cmd) {
            AutomationContract.Command.START -> context.startActivity(QuickStart.intent(context))
            AutomationContract.Command.STOP -> ProjectionService.stop(context)
            AutomationContract.Command.LOCK_SCREEN -> {
                val lockIntent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                context.startActivity(lockIntent)
            }
            AutomationContract.Command.CYCLE_JOYSTICK_PROFILE -> {
                val store = SettingsStore.open(context)
                val s = store.load()
                val next = CustomJoystickEditor.nextProfile(s.joystickProfile)
                store.save(s.copy(joystickProfile = next, joystick = next.preset))
            }
            AutomationContract.Command.TOGGLE_INFO_RING -> {
                val store = SettingsStore.open(context)
                val s = store.load()
                store.save(s.copy(infoRing = !s.infoRing))
            }
            AutomationContract.Command.RETRY_PANEL,
            AutomationContract.Command.SPEAK_STATUS,
            -> RideDiagnostics.log("automation", "action queued for active session: ${cmd.name}")
        }
    }
}
