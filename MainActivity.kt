package com.dukaan.soundbox

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private var speaker: Speaker? = null

    private lateinit var statusCard: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var statusBtn: Button
    private lateinit var totalText: TextView
    private lateinit var countText: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var voiceNote: TextView

    private val teal = Color.parseColor("#0B6E8A")
    private val ink = Color.parseColor("#16211C")
    private val muted = Color.parseColor("#5D6B64")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun bg(color: Int, radius: Int = 12, stroke: Int? = null): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(radius).toFloat()
        if (stroke != null) g.setStroke(dp(1), stroke)
        return g
    }

    private fun label(text: String, size: Float = 15f, color: Int = ink, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(null, Typeface.BOLD)
        return t
    }

    private fun button(text: String, primary: Boolean, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 15f
        b.setTextColor(if (primary) Color.WHITE else ink)
        b.background = if (primary) bg(teal) else bg(Color.WHITE, 12, Color.parseColor("#D6DAD3"))
        b.setOnClickListener { onClick() }
        return b
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(16), dp(14), dp(16), dp(14))
        c.background = bg(Color.WHITE, 14, Color.parseColor("#D6DAD3"))
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(14)
        c.layoutParams = lp
        return c
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        speaker = Speaker(this) { runOnUiThread { updateVoiceNote() } }

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.parseColor("#EEF0EC"))
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(20), dp(16), dp(32))
        scroll.addView(root)
        setContentView(scroll)

        root.addView(label("दुकान साउंडबॉक्स", 24f, ink, true))
        val sub = label("UPI पेमेंट आते ही हिंदी में बोलता है", 14f, muted)
        sub.setPadding(0, 0, 0, dp(14))
        root.addView(sub)

        // 1. Permission status
        statusCard = card()
        statusText = label("", 16f, ink, true)
        statusBtn = button("सूचना की अनुमति दें", true) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        val sbLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        sbLp.topMargin = dp(10)
        statusBtn.layoutParams = sbLp
        statusCard.addView(statusText)
        statusCard.addView(statusBtn)
        root.addView(statusCard)

        // 2. Totals
        val stats = LinearLayout(this)
        stats.orientation = LinearLayout.HORIZONTAL
        val totalBox = card()
        totalBox.addView(label("आज का कुल", 12f, muted))
        totalText = label("₹0", 28f, ink, true)
        totalBox.addView(totalText)
        val countBox = card()
        countBox.addView(label("भुगतान", 12f, muted))
        countText = label("0", 28f, ink, true)
        countBox.addView(countText)
        totalBox.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f).apply { rightMargin = dp(10) }
        countBox.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        stats.addView(totalBox)
        stats.addView(countBox)
        root.addView(stats)

        // WhatsApp par aaj ki list bhejna
        val share = button("आज की लिस्ट WhatsApp पर भेजें", true) { shareToday() }
        val shLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        shLp.bottomMargin = dp(14)
        share.layoutParams = shLp
        root.addView(share)

        // 3. Settings
        val set = card()
        set.addView(label("सेटिंग", 16f, ink, true))

        val on = CheckBox(this)
        on.text = "आवाज़ चालू रखें"
        on.isChecked = prefs.enabled
        on.setOnCheckedChangeListener { _, v -> prefs.enabled = v }
        set.addView(on)

        set.addView(label("आवाज़ (वॉल्यूम)", 13f, muted))
        val vol = SeekBar(this)
        vol.max = 8
        vol.progress = ((prefs.volume - 0.2f) / 0.1f).toInt().coerceIn(0, 8)
        vol.setOnSeekBarChangeListener(simpleSeek { p -> prefs.volume = 0.2f + p * 0.1f })
        set.addView(vol)

        set.addView(label("बोलने की गति", 13f, muted))
        val rate = SeekBar(this)
        rate.max = 14
        rate.progress = ((prefs.rate - 0.6f) / 0.05f).toInt().coerceIn(0, 14)
        rate.setOnSeekBarChangeListener(simpleSeek { p -> prefs.rate = 0.6f + p * 0.05f })
        set.addView(rate)

        val twice = CheckBox(this)
        twice.text = "शोर वाली जगह के लिए दो बार बोलें"
        twice.isChecked = prefs.twice
        twice.setOnCheckedChangeListener { _, v -> prefs.twice = v }
        set.addView(twice)

        val sApp = CheckBox(this)
        sApp.text = "ऐप का नाम भी बोलें"
        sApp.isChecked = prefs.speakApp
        sApp.setOnCheckedChangeListener { _, v -> prefs.speakApp = v }
        set.addView(sApp)

        val any = CheckBox(this)
        any.text = "सभी ऐप की सूचना सुनें (बैंक ऐप भी)"
        any.isChecked = prefs.anyApp
        any.setOnCheckedChangeListener { _, v -> prefs.anyApp = v }
        set.addView(any)

        voiceNote = label("", 12f, muted)
        voiceNote.setPadding(0, dp(6), 0, dp(6))
        set.addView(voiceNote)

        val test = button("टेस्ट: ₹250 बोलकर सुनाओ", false) {
            speaker?.speak(
                HindiSpeech.sentence(25000, if (prefs.speakApp) "फोनपे" else null),
                HindiSpeech.englishSentence(25000, if (prefs.speakApp) "PhonePe" else null),
                prefs.volume, prefs.rate, if (prefs.twice) 2 else 1
            )
        }
        set.addView(test)
        root.addView(set)

        // 4. Ledger
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        val h = label("आज के भुगतान", 16f, ink, true)
        h.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        head.addView(h)
        var armed = false
        val clear = button("हिसाब हटाओ", false) {}
        clear.setOnClickListener {
            if (armed) {
                prefs.clearToday()
                armed = false
                clear.text = "हिसाब हटाओ"
                refresh()
            } else {
                armed = true
                clear.text = "पक्का? दोबारा दबाएँ"
                clear.postDelayed({ armed = false; clear.text = "हिसाब हटाओ" }, 4000)
            }
        }
        head.addView(clear)
        root.addView(head)

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        root.addView(listBox)

        val note = label(
            "टिप: Settings में इस ऐप की बैटरी 'Unrestricted' कर दें, वरना फोन इसे बंद कर सकता है। " +
                "PhonePe, Google Pay और Paytm की सूचनाएँ फोन में चालू होनी चाहिए।",
            12f, muted
        )
        note.setPadding(0, dp(14), 0, 0)
        root.addView(note)
    }

    private fun shareToday() {
        val items = prefs.todays().sortedBy { it.ts }
        if (items.isEmpty()) {
            Toast.makeText(this, "आज अभी कोई भुगतान नहीं है", Toast.LENGTH_SHORT).show()
            return
        }
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        val sb = StringBuilder()
        sb.append("आज का हिसाब (").append(dateFmt.format(Date())).append(")\n\n")
        items.forEachIndexed { i, e ->
            sb.append(i + 1).append(". ")
                .append(timeFmt.format(Date(e.ts))).append("  ")
                .append(HindiSpeech.inr(e.paise)).append("  ")
                .append(e.app).append("\n")
        }
        sb.append("\nकुल: ").append(HindiSpeech.inr(items.sumOf { it.paise }))
            .append(" (").append(items.size).append(" भुगतान)")

        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/plain"
        send.putExtra(Intent.EXTRA_TEXT, sb.toString())
        try {
            // Pehle seedha WhatsApp, na mile to phone ki share list.
            val wa = Intent(send)
            wa.setPackage("com.whatsapp")
            startActivity(wa)
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent.createChooser(send, "भेजें"))
        }
    }

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) { if (fromUser) onChange(p) }
        override fun onStartTrackingTouch(s: SeekBar) {}
        override fun onStopTrackingTouch(s: SeekBar) {}
    }

    private fun listenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(this, PaymentListenerService::class.java)
        return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
    }

    private fun updateVoiceNote() {
        val s = speaker
        voiceNote.text = if (s != null && s.hindiOk) "हिंदी आवाज़ तैयार है।"
        else "हिंदी आवाज़ नहीं मिली, अभी अंग्रेज़ी में बोलेगा। Settings > Text-to-speech में हिंदी वॉइस डाउनलोड करें।"
    }

    private fun refresh() {
        val ok = listenerEnabled()
        statusText.text = if (ok) "चालू है: पेमेंट आते ही बोलेगा" else "बंद है: पहले सूचना की अनुमति दें"
        statusText.setTextColor(if (ok) Color.parseColor("#1D7A46") else Color.parseColor("#B3261E"))
        statusBtn.visibility = if (ok) View.GONE else View.VISIBLE

        val items = prefs.todays().sortedByDescending { it.ts }
        totalText.text = HindiSpeech.inr(items.sumOf { it.paise })
        countText.text = items.size.toString()

        listBox.removeAllViews()
        if (items.isEmpty()) {
            val e = label("अभी कोई भुगतान नहीं। पहला पेमेंट आते ही यहाँ दिखेगा।", 14f, muted)
            e.setPadding(0, dp(8), 0, 0)
            listBox.addView(e)
        }
        val tf = DateFormat.getTimeInstance(DateFormat.SHORT)
        for (en in items) {
            val row = card()
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            (row.layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(8)

            val left = LinearLayout(this)
            left.orientation = LinearLayout.VERTICAL
            left.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            left.addView(label(HindiSpeech.inr(en.paise), 20f, ink, true))
            left.addView(label(en.app + " · " + tf.format(Date(en.ts)), 14f, teal, true))
            row.addView(left)

            val again = button("फिर बोलो", false) {
                speaker?.speak(
                    HindiSpeech.sentence(en.paise, null),
                    HindiSpeech.englishSentence(en.paise, null),
                    prefs.volume, prefs.rate, 1
                )
            }
            val del = button("हटाओ", false) { prefs.remove(en.id); refresh() }
            del.setTextColor(Color.parseColor("#B3261E"))
            row.addView(again)
            row.addView(del)
            listBox.addView(row)
        }
        updateVoiceNote()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        speaker?.shutdown()
        speaker = null
        super.onDestroy()
    }
}
