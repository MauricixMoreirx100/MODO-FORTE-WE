package com.modofuerte.app

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.modofuerte.app.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)
        NotificationHelper.createChannels(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setupUi()
        syncServices()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun setupUi() {
        // Modo automatico
        binding.switchAutoVibrate.isChecked = prefs.autoVibrateEnabled
        binding.sliderDelayMinutes.value = prefs.delayMinutes.toFloat().coerceIn(5f, 240f)
        updateDelayLabel(prefs.delayMinutes)

        binding.switchAutoVibrate.setOnCheckedChangeListener { _, isChecked ->
            prefs.autoVibrateEnabled = isChecked
            syncServices()
        }

        binding.sliderDelayMinutes.addOnChangeListener { _, value, _ ->
            val mins = value.toInt()
            prefs.delayMinutes = mins
            updateDelayLabel(mins)
        }

        // Horario fijo
        binding.switchFixedSchedule.isChecked = prefs.fixedScheduleEnabled
        updateFixedTimeLabel()

        binding.switchFixedSchedule.setOnCheckedChangeListener { _, isChecked ->
            prefs.fixedScheduleEnabled = isChecked
            if (isChecked) {
                ModoFuerteScheduler.scheduleDailyFixedWarning(this, prefs.fixedHour, prefs.fixedMinute)
            } else {
                ModoFuerteScheduler.cancelDailyFixedWarning(this)
            }
        }

        binding.btnPickTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hourOfDay, minute ->
                    prefs.fixedHour = hourOfDay
                    prefs.fixedMinute = minute
                    updateFixedTimeLabel()
                    if (prefs.fixedScheduleEnabled) {
                        ModoFuerteScheduler.scheduleDailyFixedWarning(this, hourOfDay, minute)
                    }
                },
                prefs.fixedHour,
                prefs.fixedMinute,
                true
            ).show()
        }

        // Volumen objetivo
        binding.sliderVolumePercent.value = prefs.volumePercent.toFloat().coerceIn(30f, 100f)
        binding.tvVolumeLabel.text = "Volumen del Modo Fuerte: ${prefs.volumePercent}%"
        binding.sliderVolumePercent.addOnChangeListener { _, value, _ ->
            val pct = value.toInt()
            prefs.volumePercent = pct
            binding.tvVolumeLabel.text = "Volumen del Modo Fuerte: $pct%"
        }

        // Permiso No Molestar
        binding.btnGrantDnd.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }

        // Probar aviso de 1 minuto ahora
        binding.btnTestWarning.setOnClickListener {
            NotificationHelper.showOneMinuteWarning(this, prefs.volumePercent)
            ModoFuerteScheduler.scheduleFinalActivationInOneMinute(this)
            Toast.makeText(
                this,
                "Aviso enviado. Revisa tu barra de notificaciones.",
                Toast.LENGTH_SHORT
            ).show()
        }

        // Activar Modo Fuerte ahora mismo
        binding.btnActivateNow.setOnClickListener {
            ModoFuerteReceiver.activateModoFuerte(this)
            refreshStatus()
            Toast.makeText(this, "Modo Fuerte activado.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateDelayLabel(mins: Int) {
        val label = if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            if (m == 0) "$h h" else "${h}h ${m}m"
        } else {
            "$mins minutos"
        }
        binding.tvDelayLabel.text = "Activar Modo Fuerte después de: $label"
    }

    private fun updateFixedTimeLabel() {
        val target = String.format(Locale.getDefault(), "%02d:%02d", prefs.fixedHour, prefs.fixedMinute)
        var warnMin = prefs.fixedMinute - 1
        var warnHour = prefs.fixedHour
        if (warnMin < 0) {
            warnMin = 59
            warnHour = (warnHour + 23) % 24
        }
        val warn = String.format(Locale.getDefault(), "%02d:%02d", warnHour, warnMin)
        binding.tvFixedTime.text = "Hora: $target (aviso a las $warn)"
    }

    private fun syncServices() {
        val serviceIntent = Intent(this, VibrateMonitorService::class.java)
        if (prefs.autoVibrateEnabled) {
            ContextCompat.startForegroundService(this, serviceIntent)
        } else {
            stopService(serviceIntent)
            ModoFuerteScheduler.cancelAutoVibrateWarning(this)
        }
        if (prefs.fixedScheduleEnabled) {
            ModoFuerteScheduler.scheduleDailyFixedWarning(this, prefs.fixedHour, prefs.fixedMinute)
        }
    }

    private fun refreshStatus() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val modeText = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> "Vibración"
            AudioManager.RINGER_MODE_SILENT -> "Silencio"
            else -> "Sonido normal"
        }
        binding.tvCurrentMode.text = "Estado actual: $modeText"

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            binding.tvPermissionStatus.text = "Permiso de control de sonido: Concedido"
            binding.btnGrantDnd.isEnabled = false
        } else {
            binding.tvPermissionStatus.text = "Falta permiso de No Molestar para salir de vibrador automáticamente"
            binding.btnGrantDnd.isEnabled = true
        }
    }
}
