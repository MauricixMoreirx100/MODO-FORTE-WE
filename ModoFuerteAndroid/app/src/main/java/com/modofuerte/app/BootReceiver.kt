package com.modofuerte.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = PrefsManager(context)
        if (prefs.autoVibrateEnabled) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, VibrateMonitorService::class.java)
            )
        }
        if (prefs.fixedScheduleEnabled) {
            ModoFuerteScheduler.scheduleDailyFixedWarning(
                context, prefs.fixedHour, prefs.fixedMinute
            )
        }
    }
}
