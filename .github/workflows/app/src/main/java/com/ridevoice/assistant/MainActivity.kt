package com.ridevoice.assistant

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.ridevoice.assistant.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var selectedInterval = 15
    private var isRidingActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("RideVoicePrefs", MODE_PRIVATE)

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("READ_NOTIFS", isChecked).apply()
        }

        binding.btnPermissions.setOnClickListener { requestAllPermissions() }

        binding.btn1Min.setOnClickListener { setInterval(1) }
        binding.btn5Min.setOnClickListener { setInterval(5) }
        binding.btn10Min.setOnClickListener { setInterval(10) }
        binding.btn15Min.setOnClickListener { setInterval(15) }
        binding.btn30Min.setOnClickListener { setInterval(30) }
        binding.btn1Hour.setOnClickListener { setInterval(60) }

        binding.btnStartRiding.setOnClickListener {
            if (!isRidingActive) {
                isRidingActive = true
                binding.btnStartRiding.text = "STOP RIDING MODE (بند کریں)"
                binding.statusText.text = "سسٹم ایکٹو • ہر $selectedInterval منٹ بعد وقت بتائے گا"
                val intent = Intent(this, VoiceAssistantService::class.java).apply {
                    putExtra("INTERVAL", selectedInterval)
                }
                ContextCompat.startForegroundService(this, intent)
            } else {
                isRidingActive = false
                binding.btnStartRiding.text = "START RIDING MODE (رائڈنگ آن کریں)"
                binding.statusText.text = "سسٹم بند ہے • بائیک موڈ آف"
                stopService(Intent(this, VoiceAssistantService::class.java))
            }
        }

        binding.btnTestVoice.setOnClickListener {
            val intent = Intent(this, VoiceAssistantService::class.java).apply {
                action = "TEST_VOICE"
                putExtra("INTERVAL", selectedInterval)
            }
            ContextCompat.startForegroundService(this, intent)
        }
    }

    private fun setInterval(mins: Int) {
        selectedInterval = mins
        binding.selectedIntervalText.text = "منتخب وقفہ: ہر $mins منٹ بعد"
        Toast.makeText(this, "وقفہ $mins منٹ سیٹ ہو گیا", Toast.LENGTH_SHORT).show()
    }

    private fun requestAllPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 102)
        }
        val cn = ComponentName(this, NotificationReaderService::class.java)
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (flat == null || !flat.contains(cn.flattenToString())) {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            Toast.makeText(this, "RideVoice Notification Listener کو آن کریں", Toast.LENGTH_LONG).show()
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}
