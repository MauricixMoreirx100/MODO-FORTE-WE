package com.modofuerte.app

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.IBinder

class VibrateMonitorService : Service() {

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != AudioManager.RINGER_MODE_CHANGED_ACTION) return
            val prefs = PrefsManager(context)
            if (!prefs.autoVibrateEnabled) return

            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            when (audio.ringerMode) {
                AudioManager.RINGER_MODE_VIBRATE,
                AudioManager.RINGER_MODE_SILENT -> {
                    ModoFuerteScheduler.scheduleAutoVibrateWarning(context, prefs.delayMinutes)
                }
                AudioManager.RINGER_MODE_NORMAL -> {
                    ModoFuerteScheduler.cancelAutoVibrateWarning(context)
                    ModoFuerteScheduler.cancelFinalActivation(context)
                    NotificationHelper.dismissWarning(context)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        startForeground(
            NotificationHelper.NOTIF_ID_MONITOR,
            NotificationHelper.buildMonitorNotification(this)
        )
        registerReceiver(ringerReceiver, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(ringerReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
