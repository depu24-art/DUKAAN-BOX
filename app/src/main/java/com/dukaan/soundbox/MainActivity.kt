package com.dukaan.soundbox

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private var speaker: Speaker? = null

    private lateinit var statusCard: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var statusBtn: Button
    private lateinit var inTotal: TextView
    private lateinit var inCount: TextView
    private lateinit var outTotal: TextView
    private lateinit var outCount: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var voiceNote: TextView

    private val teal = Color.parseColor("#0B6E8A")
    private val ink = Color.parseColor("#16211C")
    private val muted = Color.parseColor("#5D6B64")
    private val green = Color.parseColor("#1D7A46")
    private val greenBg = Color.parseColor("#E8F5EC")
    private val red = Color.parseColor("#B3261E")
    private val redBg = Color.parseColor("#FDECEA")
    private val line = Color.parseColor("#D6DAD3")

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
        b.background = if (primary) bg(teal) else bg(Color.WHITE, 12, line)
        b.setOnClickListener { onClick() }
        return b
    }

    private fun card(fill: Int = Color.WHITE, stroke: Int = line): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(16), dp(14), dp(16), dp(14))
        c.background = bg(fill, 14, stroke)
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

        // 2. Totals: hara = paisa aaya, laal = paisa gaya
        val stats = LinearLayout(this)
        stats.orientation = LinearLayout.HORIZONTAL
        val inBox = card(greenBg, green)
        inBox.addView(label("आज आया", 12f, green, true))
        inTotal = label("₹0", 24f, green, true)
        inBox.addView(inTotal)
        inCount = label("0 भुगतान", 12f, green)
        inBox.addView(inCount)
        val outBox = card(redBg, red)
        outBox.addView(label("आज गया", 12f, red, true))
        outTotal = label("₹0", 24f, red, true)
        outBox.addView(outTotal)
        outCount = label("0 भुगतान", 12f, red)
        outBox.addView(outCount)
        inBox.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(10) }
        outBox.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        stats.addView(inBox)
        stats.addView(outBox)
        root.addView(stats)

        // 3. Aaj ka hisaab bhejna / download karna
        val share = button("आज की लिस्ट WhatsApp पर भेजें", true) { shareTextToday() }
        val shLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        shLp.bottomMargin = dp(8)
        share.layoutParams = shLp
        root.addView(share)

        val fileRow = LinearLayout(this)
        fileRow.orientation = LinearLayout.HORIZONTAL
        val dl = button("फ़ाइल डाउनलोड करें", false) { downloadToday() }
        dl.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) }
        val sf = button("फ़ाइल WhatsApp पर भेजें", false) { shareFileToday() }
        sf.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        fileRow.addView(dl)
        fileRow.addView(sf)
        val frLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        frLp.bottomMargin = dp(14)
        fileRow.layoutParams = frLp
        root.addView(fileRow)

        // 4. Settings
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

        val sDebit = CheckBox(this)
        sDebit.text = "पैसे जाने पर भी बोलें (शुरू में बंद)"
        sDebit.isChecked = prefs.speakDebit
        sDebit.setOnCheckedChangeListener { _, v -> prefs.speakDebit = v }
        set.addView(sDebit)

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

        // 5. Ledger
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
            "हरा = पैसा आया, लाल = पैसा गया।\n" +
                "बैंक और खाता नंबर (आखिरी 4 अंक) तभी दिखता है जब बैंक का SMS आए। " +
                "इसके लिए Messages ऐप की सूचना चालू रखें।\n" +
                "टिप: Settings में इस ऐप की बैटरी 'Unrestricted' कर दें, वरना फोन इसे बंद कर सकता है।",
            12f, muted
        )
        note.setPadding(0, dp(14), 0, 0)
        root.addView(note)
    }

    // ---------- Hisaab: text, file, WhatsApp ----------

    private fun todayItems(): List<Entry> = prefs.todays().sortedBy { it.ts }

    private fun isCredit(e: Entry) = e.type == "C"

    private fun acctText(e: Entry): String {
        val parts = mutableListOf<String>()
        if (e.bank.isNotEmpty()) parts.add(e.bank)
        if (e.acct.isNotEmpty()) parts.add("खाता XX" + e.acct)
        return parts.joinToString(" · ")
    }

    private fun sum(items: List<Entry>, credit: Boolean): Long =
        items.filter { isCredit(it) == credit }.sumOf { it.paise }

    private fun buildText(items: List<Entry>): String {
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        val sb = StringBuilder()
        sb.append("आज का हिसाब (").append(dateFmt.format(Date())).append(")\n\n")
        items.forEachIndexed { i, e ->
            sb.append(i + 1).append(". ")
                .append(timeFmt.format(Date(e.ts))).append("  ")
                .append(if (isCredit(e)) "आया +" else "गया -")
                .append(HindiSpeech.inr(e.paise)).append("  ")
                .append(e.app)
            val a = acctText(e)
            if (a.isNotEmpty()) sb.append("  (").append(a).append(")")
            sb.append("\n")
        }
        val ins = items.filter { isCredit(it) }
        val outs = items.filter { !isCredit(it) }
        sb.append("\nकुल आया: ").append(HindiSpeech.inr(sum(items, true)))
            .append(" (").append(ins.size).append(" भुगतान)")
        sb.append("\nकुल गया: ").append(HindiSpeech.inr(sum(items, false)))
            .append(" (").append(outs.size).append(" भुगतान)")
        return sb.toString()
    }

    private fun csvCell(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    private fun rupees(paise: Long) = String.format(Locale.ENGLISH, "%.2f", paise / 100.0)

    private fun buildCsv(items: List<Entry>): String {
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        val sb = StringBuilder("﻿") // BOM, taaki Excel mein Hindi theek dikhe
        sb.append("Date,Time,Type,Amount,App,Bank,Account\n")
        for (e in items) {
            sb.append(dateFmt.format(Date(e.ts))).append(",")
                .append(timeFmt.format(Date(e.ts))).append(",")
                .append(if (isCredit(e)) "Credit" else "Debit").append(",")
                .append(rupees(e.paise)).append(",")
                .append(csvCell(e.app)).append(",")
                .append(csvCell(e.bank)).append(",")
                .append(csvCell(if (e.acct.isEmpty()) "" else "XX" + e.acct)).append("\n")
        }
        sb.append(",,Total Credit,").append(rupees(sum(items, true))).append(",,,\n")
        sb.append(",,Total Debit,").append(rupees(sum(items, false))).append(",,,\n")
        return sb.toString()
    }

    /** CSV ko phone ke Downloads folder mein rakhta hai. Android 10 ya naya chahiye. */
    private fun saveCsv(items: List<Entry>): Uri? {
        if (Build.VERSION.SDK_INT < 29) {
            Toast.makeText(this, "इस फोन में फ़ाइल सेव नहीं हो सकती, टेक्स्ट भेजें", Toast.LENGTH_LONG).show()
            return null
        }
        return try {
            val name = "hisaab-" + SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date()) + ".csv"
            val values = ContentValues()
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) {
                null
            } else {
                val out = contentResolver.openOutputStream(uri)
                if (out == null) {
                    null
                } else {
                    out.use { it.write(buildCsv(items).toByteArray(Charsets.UTF_8)) }
                    uri
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun sendToWhatsApp(send: Intent) {
        try {
            // Pehle seedha WhatsApp, na mile to phone ki share list.
            val wa = Intent(send)
            wa.setPackage("com.whatsapp")
            startActivity(wa)
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent.createChooser(send, "भेजें"))
        }
    }

    private fun noPaymentsToday(items: List<Entry>): Boolean {
        if (items.isEmpty()) {
            Toast.makeText(this, "आज अभी कोई भुगतान नहीं है", Toast.LENGTH_SHORT).show()
            return true
        }
        return false
    }

    private fun shareTextToday() {
        val items = todayItems()
        if (noPaymentsToday(items)) return
        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/plain"
        send.putExtra(Intent.EXTRA_TEXT, buildText(items))
        sendToWhatsApp(send)
    }

    private fun downloadToday() {
        val items = todayItems()
        if (noPaymentsToday(items)) return
        val uri = saveCsv(items)
        if (uri != null) {
            Toast.makeText(this, "सेव हो गया: Files ऐप > Downloads > hisaab-आज की तारीख.csv", Toast.LENGTH_LONG).show()
        } else if (Build.VERSION.SDK_INT >= 29) {
            Toast.makeText(this, "फ़ाइल सेव नहीं हो पाई", Toast.LENGTH_LONG).show()
        }
    }

    private fun shareFileToday() {
        val items = todayItems()
        if (noPaymentsToday(items)) return
        val uri = saveCsv(items)
        if (uri == null) return
        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/csv"
        send.putExtra(Intent.EXTRA_STREAM, uri)
        send.clipData = ClipData.newRawUri("", uri)
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        sendToWhatsApp(send)
    }

    // ---------- Screen ----------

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
        statusText.setTextColor(if (ok) green else red)
        statusBtn.visibility = if (ok) View.GONE else View.VISIBLE

        val all = prefs.todays().sortedByDescending { it.ts }
        inTotal.text = HindiSpeech.inr(sum(all, true))
        inCount.text = all.count { isCredit(it) }.toString() + " भुगतान"
        outTotal.text = HindiSpeech.inr(sum(all, false))
        outCount.text = all.count { !isCredit(it) }.toString() + " भुगतान"

        listBox.removeAllViews()
        if (all.isEmpty()) {
            val e = label("अभी कोई भुगतान नहीं। पहला पेमेंट आते ही यहाँ दिखेगा।", 14f, muted)
            e.setPadding(0, dp(8), 0, 0)
            listBox.addView(e)
        }
        val tf = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        for (en in all) {
            val credit = isCredit(en)
            val tone = if (credit) green else red
            val row = card(if (credit) greenBg else redBg, tone)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            (row.layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(8)

            val left = LinearLayout(this)
            left.orientation = LinearLayout.VERTICAL
            left.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            left.addView(label((if (credit) "+ " else "- ") + HindiSpeech.inr(en.paise), 20f, tone, true))
            left.addView(label((if (credit) "आया" else "गया") + " · " + en.app + " · " + tf.format(Date(en.ts)), 14f, tone, true))
            val a = acctText(en)
            if (a.isNotEmpty()) left.addView(label(a, 12f, muted))
            row.addView(left)

            val again = button("फिर बोलो", false) {
                speaker?.speak(
                    HindiSpeech.sentence(en.paise, null, credit),
                    HindiSpeech.englishSentence(en.paise, null, credit),
                    prefs.volume, prefs.rate, 1
                )
            }
            val del = button("हटाओ", false) { prefs.remove(en.id); refresh() }
            del.setTextColor(red)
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
