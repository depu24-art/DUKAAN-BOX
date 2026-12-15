package com.dukaan.soundbox

import java.util.Locale

data class AppInfo(val pkg: String, val label: String, val say: String)

/** credit = paisa aaya (true) ya gaya (false). acct = khate ke aakhri 4 digit. */
data class Parsed(val credit: Boolean, val paise: Long, val acct: String, val bank: String)

/** Notification ke text se paisa aaya/gaya pehchanna, rashi, bank aur khata nikalna. */
object PaymentParser {
    // Best-effort list. Koi app yahan na ho to app mein "सभी ऐप की सूचना सुनें" on kar do.
    // SMS apps ka say khaali hai: SMS se aaya paisa bina app ka naam liye bolta hai.
    val APPS = listOf(
        AppInfo("com.phonepe.app", "PhonePe", "फोनपे"),
        AppInfo("com.phonepe.app.business", "PhonePe Business", "फोनपे"),
        AppInfo("com.google.android.apps.nbu.paisa.user", "Google Pay", "गूगल पे"),
        AppInfo("com.google.android.apps.nbu.paisa.merchant", "Google Pay Business", "गूगल पे"),
        AppInfo("net.one97.paytm", "Paytm", "पेटीएम"),
        AppInfo("com.paytm.business", "Paytm Business", "पेटीएम"),
        AppInfo("in.org.npci.upiapp", "BHIM", "भीम"),
        AppInfo("com.google.android.apps.messaging", "SMS", ""),
        AppInfo("com.android.mms", "SMS", ""),
        AppInfo("com.samsung.android.messaging", "SMS", ""),
        AppInfo("com.motorola.messaging", "SMS", "")
    )

    fun appFor(pkg: String): AppInfo? = APPS.firstOrNull { it.pkg == pkg }

    private val amountRe = Regex(
        """(?:₹|(?<![\p{L}])(?:rs\.?|inr))\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    // "A/c XX1234", "a/c no. XXXXXXXX5678", "account ending 7788", "A/C *4321", "खाता XX1234"
    private val acctRe = Regex(
        """(?<![\p{L}])(?:a/?c|acct?|account|खाता|खाते)\.?\s*(?:no\.?|number|ending(?:\s+with|\s+in)?|नंबर|:)?\s*[xX*•.\-]*\s*([0-9]{3,18})(?![0-9])""",
        RegexOption.IGNORE_CASE
    )

    private val creditWords = listOf(
        "received", "credited", "paid you", "sent you", "ने आपको", "प्राप्त", "जमा"
    )
    private val debitWords = listOf(
        "debited", "you paid", "paid to", "paid ₹", "paid rs", "paid inr", "you sent", "sent to",
        "sent ₹", "sent rs", "sent inr", "withdrawn", "डेबिट"
    )
    private val blockedWords = listOf(
        "failed", "declined", "cashback", "reward", "requested", "collect request",
        "will be credited", "not credited", "unsuccessful", "reversed", "otp", "pending",
        "scratch card", "offer"
    )

    // Lamba/khaas naam pehle. Text mein jo bank sabse pehle aaye wahi liya jata hai.
    private val BANKS = listOf(
        "state bank" to "SBI",
        "sbi" to "SBI",
        "hdfc" to "HDFC Bank",
        "icici" to "ICICI Bank",
        "axis" to "Axis Bank",
        "kotak" to "Kotak Bank",
        "punjab national" to "PNB",
        "pnb" to "PNB",
        "bank of baroda" to "Bank of Baroda",
        "canara" to "Canara Bank",
        "union bank" to "Union Bank",
        "idfc" to "IDFC First Bank",
        "yes bank" to "Yes Bank",
        "indusind" to "IndusInd Bank",
        "paytm payments bank" to "Paytm Payments Bank",
        "airtel payments bank" to "Airtel Payments Bank",
        "india post" to "India Post Bank",
        "ippb" to "India Post Bank",
        "indian bank" to "Indian Bank",
        "bank of india" to "Bank of India",
        "central bank" to "Central Bank",
        "federal bank" to "Federal Bank",
        "bandhan" to "Bandhan Bank",
        "rbl" to "RBL Bank",
        "uco bank" to "UCO Bank",
        "karnataka bank" to "Karnataka Bank",
        "south indian bank" to "South Indian Bank",
        "au small" to "AU Small Finance Bank"
    )
    private val bankRes = BANKS.map {
        Regex("(?<![\\p{L}])" + Regex.escape(it.first) + "(?![\\p{L}])", RegexOption.IGNORE_CASE) to it.second
    }

    /** "250", "1,250.50" jaisa text paise mein. Galat ho ya 0 ho to null. */
    fun toPaise(raw: String): Long? {
        val t = raw.replace(",", "").replace("₹", "").trim()
        if (!Regex("""[0-9]+(\.[0-9]{0,2})?""").matches(t)) return null
        val parts = t.split(".")
        val rupees = parts[0].toLongOrNull() ?: return null
        val paise = if (parts.size > 1 && parts[1].isNotEmpty()) parts[1].padEnd(2, '0').take(2).toLong() else 0L
        val total = rupees * 100 + paise
        if (total <= 0L || rupees > 99_999_999L) return null
        return total
    }

    private fun firstIndex(low: String, words: List<String>): Int {
        var best = -1
        for (w in words) {
            val i = low.indexOf(w)
            if (i >= 0 && (best < 0 || i < best)) best = i
        }
        return best
    }

    fun bankOf(text: String): String {
        var bestPos = -1
        var bestName = ""
        for ((re, name) in bankRes) {
            val m = re.find(text) ?: continue
            if (bestPos < 0 || m.range.first < bestPos) {
                bestPos = m.range.first
                bestName = name
            }
        }
        return bestName
    }

    fun acctOf(text: String): String {
        val m = acctRe.find(text) ?: return ""
        return m.groupValues[1].takeLast(4)
    }

    /** Sirf tab Parsed deta hai jab notification "paisa aaya" ya "paisa gaya" jaisa lage. */
    fun parse(text: String): Parsed? {
        val low = text.lowercase(Locale.ROOT)
        if (blockedWords.any { low.contains(it) }) return null
        val c = firstIndex(low, creditWords)
        val d = firstIndex(low, debitWords)
        if (c < 0 && d < 0) return null
        // Dono shabd hon (jaise "debited ... credited to") to jo pehle aaye wahi asli hai.
        val credit = if (c < 0) false else if (d < 0) true else c < d
        val m = amountRe.find(text) ?: return null
        val paise = toPaise(m.groupValues[1]) ?: return null
        return Parsed(credit, paise, acctOf(text), bankOf(text))
    }
}
