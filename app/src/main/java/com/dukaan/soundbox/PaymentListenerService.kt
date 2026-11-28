package com.dukaan.soundbox

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Payment apps ki notification sunta hai aur paisa aane par bolta hai. */
class PaymentListenerService : NotificationListenerService() {
    private lateinit var prefs: Prefs
    private var speaker: Speaker? = null
    private var lastKey = ""
    private var lastTime = 0L

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        speaker = Speaker(this)
    }

    override fun onDestroy() {
        speaker?.shutdown()
        speaker = null
        super.onDestroy()
    }

    override fun onListenerDisconnected() {
        // System ne band kar diya ho to wapas judne ki koshish.
        try {
            requestRebind(ComponentName(this, PaymentListenerService::class.java))
        } catch (e: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!prefs.enabled) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val app = PaymentParser.appFor(sbn.packageName)
        if (app == null && !prefs.anyApp) return

        val ex = n.extras
        val text = listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT)
            .mapNotNull { ex.getCharSequence(it)?.toString() }
            .distinct()
            .joinToString(" ")
        if (text.isBlank()) return

        val paise = PaymentParser.parse(text) ?: return

        // Ek hi notification update hokar dobara aaye to dobara na bole.
        val key = sbn.packageName + ":" + paise
        val now = System.currentTimeMillis()
        if (key == lastKey && now - lastTime < 8000L) return
        lastKey = key
        lastTime = now

        val label = app?.label ?: sbn.packageName
        prefs.add(paise, label)

        val say = if (prefs.speakApp) app?.say else null
        val name = if (prefs.speakApp) app?.label else null
        speaker?.speak(
            HindiSpeech.sentence(paise, say),
            HindiSpeech.englishSentence(paise, name),
            prefs.volume,
            prefs.rate,
            if (prefs.twice) 2 else 1
        )
    }
}
