package com.ridevoice.assistant

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import java.util.Calendar
import java.util.Locale

class VoiceAssistantService : Service(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private val handler = Handler(Looper.getMainLooper())
    private var timeIntervalMinutes = 15
    private var isRunning = false
    private var isTtsReady = false

    private val timeRunnable = object : Runnable {
        override fun run() {
            if (isRunning && isTtsReady) {
                announceStatus()
                handler.postDelayed(this, (timeIntervalMinutes * 60 * 1000).toLong())
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        timeIntervalMinutes = intent?.getIntExtra("INTERVAL", 15) ?: 15

        val channelId = "RIDE_VOICE_SERVICE"
        val channel = NotificationChannel(
            channelId,
            "RideVoice Active",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("RideVoice Assistant آن ہے")
            .setContentText("ہر $timeIntervalMinutes منٹ بعد وقت اور الرٹس سنائے جا رہے ہیں")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()

        startForeground(1, notification)

        if (action == "TEST_VOICE") {
            if (isTtsReady) announceStatus()
            return START_NOT_STICKY
        }

        isRunning = true
        handler.removeCallbacks(timeRunnable)
        handler.postDelayed(timeRunnable, (timeIntervalMinutes * 60 * 1000).toLong())

        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts.setLanguage(Locale("ur", "PK"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.language = Locale.US
            }
            isTtsReady = true
            tts.speak("رائڈنگ موڈ آن ہو گیا ہے۔", TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private fun announceStatus() {
        val calendar = Calendar.getInstance()
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        var hour = calendar.get(Calendar.HOUR)
        if (hour == 0) hour = 12
        val minute = calendar.get(Calendar.MINUTE)
        val period = if (hour24 < 12) "صبح" else if (hour24 < 17) "دوپہر" else if (hour24 < 20) "شام" else "رات"

        val timeMsg = if (minute == 0) {
            "اس وقت $period کے $hour بج چکے ہیں۔"
        } else {
            "اس وقت $period کے $hour بج کر $minute منٹ ہو چکے ہیں۔"
        }

        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
            registerReceiver(null, filter)
        }
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val batteryMsg = if (level in 1..20) " خبردار، موبائل کی بیٹری $level فیصد رہ گئی ہے۔" else ""

        val namazMsg = when (hour24) {
            5 -> " فجر کی نماز کا وقت ہے۔"
            13 -> " ظہر کی نماز کا وقت ہے۔"
            16 -> " عصر کی نماز کا وقت ہے۔"
            18 -> " مغرب کی نماز کا وقت ہے۔"
            20 -> " عشاء کی نماز کا وقت ہے۔"
            else -> ""
        }

        tts.speak(timeMsg + namazMsg + batteryMsg, TextToSpeech.QUEUE_ADD, null, null)
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacks(timeRunnable)
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
