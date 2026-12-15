package com.dukaan.soundbox

import java.text.NumberFormat
import java.util.Locale

/** Rashi ko Hindi shabdon mein badalna (Indian system: hazaar, lakh, karod). */
object HindiSpeech {
    private val ONES = arrayOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
        "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस",
        "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस",
        "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस",
        "चालीस", "इकतालीस", "बयालीस", "तैंतालीस", "चौवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास",
        "पचास", "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ",
        "साठ", "इकसठ", "बासठ", "तिरसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर",
        "सत्तर", "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छिहत्तर", "सतहत्तर", "अठहत्तर", "उनासी",
        "अस्सी", "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सत्तासी", "अट्ठासी", "नवासी",
        "नब्बे", "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पंचानवे", "छियानवे", "सत्तानवे", "अट्ठानवे", "निन्यानवे"
    )

    fun words(n: Long): String {
        if (n == 0L) return ONES[0]
        val parts = mutableListOf<String>()
        var rest = n
        val cr = rest / 10_000_000L
        rest %= 10_000_000L
        val lk = rest / 100_000L
        rest %= 100_000L
        val th = rest / 1_000L
        rest %= 1_000L
        val hu = rest / 100L
        val last = (rest % 100L).toInt()
        if (cr > 0) parts.add(words(cr) + " करोड़")
        if (lk > 0) parts.add(ONES[lk.toInt()] + " लाख")
        if (th > 0) parts.add(ONES[th.toInt()] + " हज़ार")
        if (hu > 0) parts.add(ONES[hu.toInt()] + " सौ")
        if (last > 0) parts.add(ONES[last])
        return parts.joinToString(" ")
    }

    /** Jaise: "फोनपे पर पाँच सौ रुपये प्राप्त हुए" */
    fun sentence(paise: Long, appSay: String?, credit: Boolean = true): String {
        val r = paise / 100
        val p = (paise % 100).toInt()
        val out = mutableListOf<String>()
        if (appSay != null) out.add(appSay + if (credit) " पर" else " से")
        if (r > 0) out.add(words(r) + if (r == 1L) " रुपया" else " रुपये")
        if (p > 0) out.add(ONES[p] + " पैसे")
        out.add(if (credit) "प्राप्त हुए" else "भेजे गए")
        return out.joinToString(" ")
    }

    /** Agar phone mein Hindi voice na ho to ye English line bolta hai. */
    fun englishSentence(paise: Long, appName: String?, credit: Boolean = true): String {
        val r = paise / 100
        val p = paise % 100
        val amt = if (p > 0L) "$r rupees and $p paise" else "$r rupees"
        return if (credit) {
            if (appName != null) "Received $amt on $appName" else "Received $amt"
        } else {
            if (appName != null) "Paid $amt via $appName" else "Paid $amt"
        }
    }

    fun inr(paise: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        nf.minimumFractionDigits = if (paise % 100L == 0L) 0 else 2
        nf.maximumFractionDigits = 2
        return "₹" + nf.format(paise / 100.0)
    }
}
