package com.modofuerte.app

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("modo_fuerte_prefs", Context.MODE_PRIVATE)

    var autoVibrateEnabled: Boolean
        get() = prefs.getBoolean("auto_vibrate_enabled", true)
        set(value) = prefs.edit().putBoolean("auto_vibrate_enabled", value).apply()

    var delayMinutes: Int
        get() = prefs.getInt("delay_minutes", 60)
        set(value) = prefs.edit().putInt("delay_minutes", value).apply()

    var fixedScheduleEnabled: Boolean
        get() = prefs.getBoolean("fixed_schedule_enabled", false)
        set(value) = prefs.edit().putBoolean("fixed_schedule_enabled", value).apply()

    var fixedHour: Int
        get() = prefs.getInt("fixed_hour", 18)
        set(value) = prefs.edit().putInt("fixed_hour", value).apply()

    var fixedMinute: Int
        get() = prefs.getInt("fixed_minute", 0)
        set(value) = prefs.edit().putInt("fixed_minute", value).apply()

    var volumePercent: Int
        get() = prefs.getInt("volume_percent", 90)
        set(value) = prefs.edit().putInt("volume_percent", value).apply()
}
