package com.dukaan.soundbox

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Payment apps aur bank SMS ki notification sunta hai. Paisa aane par bolta hai. */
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

        val parsed = PaymentParser.parse(text) ?: return

        // Ek hi notification update hokar dobara aaye to dobara na bole.
        val key = sbn.packageName + ":" + parsed.credit + ":" + parsed.paise
        val now = System.currentTimeMillis()
        if (key == lastKey && now - lastTime < 8000L) return
        lastKey = key
        lastTime = now

        val label = app?.label ?: sbn.packageName
        val isNew = prefs.addOrMerge(parsed, label, sbn.packageName)
        if (!isNew) return // Wahi payment, doosre source se. Dobara nahi bolna.
        if (!parsed.credit && !prefs.speakDebit) return // Paisa gaya: list mein likha, bola nahi.

        val named = prefs.speakApp && app != null && app.say.isNotEmpty()
        speaker?.speak(
            HindiSpeech.sentence(parsed.paise, if (named) app?.say else null, parsed.credit),
            HindiSpeech.englishSentence(parsed.paise, if (named) app?.label else null, parsed.credit),
            prefs.volume,
            prefs.rate,
            if (prefs.twice) 2 else 1
        )
    }
}
