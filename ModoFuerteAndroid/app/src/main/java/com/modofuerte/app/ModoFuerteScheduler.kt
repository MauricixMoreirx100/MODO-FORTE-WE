package com.modofuerte.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ModoFuerteScheduler {
    private const val REQ_AUTO_WARNING = 301
    private const val REQ_FINAL_ACTIVATE = 302
    private const val REQ_FIXED_SCHEDULE = 303

    private fun scheduleExact(context: Context, triggerAtMillis: Long, requestCode: Int, action: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ModoFuerteReceiver::class.java).apply {
            this.action = action
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int, action: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ModoFuerteReceiver::class.java).apply {
            this.action = action
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    /** Programa el aviso 1 minuto antes de que se cumpla el tiempo en vibrador */
    fun scheduleAutoVibrateWarning(context: Context, delayMinutes: Int) {
        val warningDelayMs = ((delayMinutes - 1).coerceAtLeast(0)) * 60_000L
        val triggerAt = System.currentTimeMillis() + warningDelayMs
        scheduleExact(context, triggerAt, REQ_AUTO_WARNING, ModoFuerteReceiver.ACTION_PRE_WARNING)
    }

    fun cancelAutoVibrateWarning(context: Context) {
        cancelAlarm(context, REQ_AUTO_WARNING, ModoFuerteReceiver.ACTION_PRE_WARNING)
    }

    /** Programa la activacion definitiva 60 segundos despues del aviso */
    fun scheduleFinalActivationInOneMinute(context: Context) {
        val triggerAt = System.currentTimeMillis() + 60_000L
        scheduleExact(context, triggerAt, REQ_FINAL_ACTIVATE, ModoFuerteReceiver.ACTION_ACTIVATE_NOW)
    }

    fun cancelFinalActivation(context: Context) {
        cancelAlarm(context, REQ_FINAL_ACTIVATE, ModoFuerteReceiver.ACTION_ACTIVATE_NOW)
    }

    /** Programa el horario fijo diario (el aviso sale 1 minuto antes de la hora elegida) */
    fun scheduleDailyFixedWarning(context: Context, hour: Int, minute: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -1) // 1 minuto antes
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleExact(context, cal.timeInMillis, REQ_FIXED_SCHEDULE, ModoFuerteReceiver.ACTION_FIXED_SCHEDULE)
    }

    fun cancelDailyFixedWarning(context: Context) {
        cancelAlarm(context, REQ_FIXED_SCHEDULE, ModoFuerteReceiver.ACTION_FIXED_SCHEDULE)
    }
}
