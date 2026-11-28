package com.modofuerte.app

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager

class ModoFuerteReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PRE_WARNING = "com.modofuerte.app.ACTION_PRE_WARNING"
        const val ACTION_ACTIVATE_NOW = "com.modofuerte.app.ACTION_ACTIVATE_NOW"
        const val ACTION_CANCEL = "com.modofuerte.app.ACTION_CANCEL"
        const val ACTION_FIXED_SCHEDULE = "com.modofuerte.app.ACTION_FIXED_SCHEDULE"

        fun activateModoFuerte(context: Context) {
            val prefs = PrefsManager(context)
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Solo cambia modo si tiene permiso de politica de notificaciones o no esta en No Molestar
            if (nm.isNotificationPolicyAccessGranted ||
                nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
            ) {
                audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }

            val pct = prefs.volumePercent.coerceIn(10, 100)
            val maxRing = audio.getStreamMaxVolume(AudioManager.STREAM_RING)
            val maxNotif = audio.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)

            val targetRing = ((maxRing * pct) / 100).coerceAtLeast(1)
            val targetNotif = ((maxNotif * pct) / 100).coerceAtLeast(1)

            audio.setStreamVolume(AudioManager.STREAM_RING, targetRing, 0)
            audio.setStreamVolume(AudioManager.STREAM_NOTIFICATION, targetNotif, 0)

            ModoFuerteScheduler.cancelFinalActivation(context)
            NotificationHelper.dismissWarning(context)
            NotificationHelper.showActivatedConfirmation(context, pct)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PrefsManager(context)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        when (intent.action) {
            ACTION_PRE_WARNING -> {
                if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                    NotificationHelper.showOneMinuteWarning(context, prefs.volumePercent)
                    ModoFuerteScheduler.scheduleFinalActivationInOneMinute(context)
                }
            }

            ACTION_FIXED_SCHEDULE -> {
                if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                    NotificationHelper.showOneMinuteWarning(context, prefs.volumePercent)
                    ModoFuerteScheduler.scheduleFinalActivationInOneMinute(context)
                }
                if (prefs.fixedScheduleEnabled) {
                    ModoFuerteScheduler.scheduleDailyFixedWarning(
                        context, prefs.fixedHour, prefs.fixedMinute
                    )
                }
            }

            ACTION_ACTIVATE_NOW -> {
                activateModoFuerte(context)
            }

            ACTION_CANCEL -> {
                ModoFuerteScheduler.cancelFinalActivation(context)
                NotificationHelper.dismissWarning(context)
            }
        }
    }
}
