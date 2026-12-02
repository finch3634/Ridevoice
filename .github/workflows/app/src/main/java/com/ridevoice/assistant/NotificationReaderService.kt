package com.ridevoice.assistant

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class NotificationReaderService : NotificationListenerService(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var isReady = false

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts.setLanguage(Locale("ur", "PK"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.language = Locale.US
            }
            isReady = true
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (!isReady || sbn == null) return
        val prefs = getSharedPreferences("RideVoicePrefs", MODE_PRIVATE)
        if (!prefs.getBoolean("READ_NOTIFS", true)) return

        val pkg = sbn.packageName
        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        if (title.isEmpty()) return

        when {
            pkg.contains("whatsapp") -> {
                tts.speak("واٹس ایپ پر $title کا پیغام: $text", TextToSpeech.QUEUE_ADD, null, null)
            }
            pkg.contains("dialer") || pkg.contains("telecom") -> {
                tts.speak("$title کی کال آ رہی ہے", TextToSpeech.QUEUE_ADD, null, null)
            }
            pkg.contains("mms") || pkg.contains("messaging") -> {
                tts.speak("$title کا ایس ایم ایس آیا ہے: $text", TextToSpeech.QUEUE_ADD, null, null)
            }
        }
    }

    override fun onDestroy() {
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
