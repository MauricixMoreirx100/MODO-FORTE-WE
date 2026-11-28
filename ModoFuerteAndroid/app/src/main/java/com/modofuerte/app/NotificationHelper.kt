package com.modofuerte.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object NotificationHelper {
    const val CHANNEL_MONITOR = "modo_fuerte_monitor"
    const val CHANNEL_WARNING = "modo_fuerte_warning_quiet"
    const val CHANNEL_CONFIRM = "modo_fuerte_confirm"

    const val NOTIF_ID_MONITOR = 1001
    const val NOTIF_ID_WARNING = 1002
    const val NOTIF_ID_CONFIRM = 1003

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val monitorChannel = NotificationChannel(
                CHANNEL_MONITOR,
                context.getString(R.string.channel_monitor_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Mantiene activo el detector de modo vibración"
            }

            val warningChannel = NotificationChannel(
                CHANNEL_WARNING,
                context.getString(R.string.channel_warning_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el aviso de 1 minuto solo en la barra superior, sin ventanas emergentes"
                setShowBadge(false)
            }

            val confirmChannel = NotificationChannel(
                CHANNEL_CONFIRM,
                context.getString(R.string.channel_confirm_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Confirma cuando el Modo Fuerte fue activado"
            }

            nm.createNotificationChannel(monitorChannel)
            nm.createNotificationChannel(warningChannel)
            nm.createNotificationChannel(confirmChannel)
        }
    }

    fun buildMonitorNotification(context: Context): Notification {
        val openIntent = Intent(context, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("Modo Fuerte activo")
            .setContentText("Vigilando el modo vibración para restaurar tu sonido.")
            .setContentIntent(openPi)
            .setOngoing(true)
            .build()
    }

    fun showOneMinuteWarning(context: Context, volumePercent: Int) {
        createChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val activateIntent = Intent(context, ModoFuerteReceiver::class.java).apply {
            action = ModoFuerteReceiver.ACTION_ACTIVATE_NOW
        }
        val activatePi = PendingIntent.getBroadcast(
            context, 201, activateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, ModoFuerteReceiver::class.java).apply {
            action = ModoFuerteReceiver.ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getBroadcast(
            context, 202, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("Modo Fuerte en 1 minuto")
            .setContentText("Se desactivará el vibrador y subirá el volumen al $volumePercent%.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "En 1 minuto tu celular saldrá del modo vibración y volverá al sonido normal con volumen al $volumePercent%. ¿Qué quieres hacer?"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(false)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_media_play,
                "Activar ahora",
                activatePi
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancelar",
                cancelPi
            )
            .build()

        nm.notify(NOTIF_ID_WARNING, notification)
    }

    fun dismissWarning(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID_WARNING)
    }

    fun showActivatedConfirmation(context: Context, volumePercent: Int) {
        createChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, CHANNEL_CONFIRM)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("Modo Fuerte activado")
            .setContentText("Sonido normal restaurado al $volumePercent%.")
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID_CONFIRM, notif)
    }
}
