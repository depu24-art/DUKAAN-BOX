package com.dukaan.soundbox

import java.util.Locale

data class AppInfo(val pkg: String, val label: String, val say: String)

/** Notification ke text se "paisa mila" pehchanna aur rashi (paise mein) nikalna. */
object PaymentParser {
    // Best-effort list. Koi app yahan na ho to app mein "सभी ऐप की सूचना सुनें" on kar do.
    val APPS = listOf(
        AppInfo("com.phonepe.app", "PhonePe", "फोनपे"),
        AppInfo("com.phonepe.app.business", "PhonePe Business", "फोनपे"),
        AppInfo("com.google.android.apps.nbu.paisa.user", "Google Pay", "गूगल पे"),
        AppInfo("com.google.android.apps.nbu.paisa.merchant", "Google Pay Business", "गूगल पे"),
        AppInfo("net.one97.paytm", "Paytm", "पेटीएम"),
        AppInfo("com.paytm.business", "Paytm Business", "पेटीएम"),
        AppInfo("in.org.npci.upiapp", "BHIM", "भीम")
    )

    fun appFor(pkg: String): AppInfo? = APPS.firstOrNull { it.pkg == pkg }

    private val amountRe = Regex(
        """(?:₹|(?<![\p{L}])(?:rs\.?|inr))\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val incoming = listOf(
        "received", "credited", "paid you", "sent you", "ने आपको", "प्राप्त", "जमा"
    )
    private val outgoing = listOf(
        "you paid", "you sent", "paid to", "sent to", "debited", "failed", "declined",
        "cashback", "reward", "requested", "collect request"
    )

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

    /** Sirf tab rashi deta hai jab notification "paisa aaya" jaisa lage. */
    fun parse(text: String): Long? {
        val low = text.lowercase(Locale.ROOT)
        if (outgoing.any { low.contains(it) }) return null
        if (incoming.none { low.contains(it) }) return null
        val m = amountRe.find(text) ?: return null
        return toPaise(m.groupValues[1])
    }
}
