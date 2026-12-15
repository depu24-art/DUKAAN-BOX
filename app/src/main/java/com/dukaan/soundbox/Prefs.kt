package com.dukaan.soundbox

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** type: "C" = paisa aaya (credit), "D" = paisa gaya (debit). acct = khate ke aakhri 4 digit. */
data class Entry(
    val id: Long,
    val ts: Long,
    val paise: Long,
    val app: String,
    val type: String = "C",
    val bank: String = "",
    val acct: String = "",
    val sources: String = ""
)

class Prefs(context: Context) {
    val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("soundbox", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) { sp.edit().putBoolean("enabled", v).apply() }

    var volume: Float
        get() = sp.getFloat("volume", 1f)
        set(v) { sp.edit().putFloat("volume", v).apply() }

    var rate: Float
        get() = sp.getFloat("rate", 0.9f)
        set(v) { sp.edit().putFloat("rate", v).apply() }

    var twice: Boolean
        get() = sp.getBoolean("twice", false)
        set(v) { sp.edit().putBoolean("twice", v).apply() }

    var speakApp: Boolean
        get() = sp.getBoolean("speakApp", true)
        set(v) { sp.edit().putBoolean("speakApp", v).apply() }

    var anyApp: Boolean
        get() = sp.getBoolean("anyApp", false)
        set(v) { sp.edit().putBoolean("anyApp", v).apply() }

    /** Paisa jaane (debit) par bhi bolna. Shuru mein band. */
    var speakDebit: Boolean
        get() = sp.getBoolean("speakDebit", false)
        set(v) { sp.edit().putBoolean("speakDebit", v).apply() }

    private fun load(): MutableList<Entry> {
        val out = mutableListOf<Entry>()
        try {
            val arr = JSONArray(sp.getString("history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Entry(
                        o.getLong("id"), o.getLong("ts"), o.getLong("paise"), o.optString("app", ""),
                        o.optString("type", "C"), o.optString("bank", ""), o.optString("acct", ""),
                        o.optString("sources", "")
                    )
                )
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun store(list: List<Entry>) {
        val arr = JSONArray()
        for (e in list.takeLast(300)) {
            arr.put(
                JSONObject()
                    .put("id", e.id).put("ts", e.ts).put("paise", e.paise).put("app", e.app)
                    .put("type", e.type).put("bank", e.bank).put("acct", e.acct)
                    .put("sources", e.sources)
            )
        }
        sp.edit().putString("history", arr.toString()).apply()
    }

    private fun startOfToday(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /**
     * Naya payment jodta hai. Ek hi payment ki notification PhonePe se bhi aati hai aur bank SMS se bhi.
     * Agar 2 minute ke andar usi rashi ka payment kisi DUSRE source se pehle se hai, to naya nahi
     * banata, bas us entry mein bank/khata jod deta hai. True = naya payment, False = purane mein mila diya.
     */
    fun addOrMerge(p: Parsed, appLabel: String, pkg: String): Boolean {
        return synchronized(LOCK) {
            val list = load()
            val now = System.currentTimeMillis()
            val type = if (p.credit) "C" else "D"
            var merged = false
            for (i in list.indices.reversed()) {
                val e = list[i]
                if (now - e.ts > 120_000L) break
                if (e.type == type && e.paise == p.paise && !e.sources.split(",").contains(pkg)) {
                    list[i] = e.copy(
                        app = if (e.app == "SMS" && appLabel != "SMS") appLabel else e.app,
                        bank = if (e.bank.isEmpty()) p.bank else e.bank,
                        acct = if (e.acct.isEmpty()) p.acct else e.acct,
                        sources = e.sources + "," + pkg
                    )
                    merged = true
                    break
                }
            }
            if (!merged) {
                list.add(Entry(now * 1000 + (list.size % 1000), now, p.paise, appLabel, type, p.bank, p.acct, pkg))
            }
            store(list)
            !merged
        }
    }

    fun todays(): List<Entry> {
        val start = startOfToday()
        return synchronized(LOCK) { load().filter { it.ts >= start } }
    }

    fun remove(id: Long) {
        synchronized(LOCK) { store(load().filter { it.id != id }) }
    }

    fun clearToday() {
        val start = startOfToday()
        synchronized(LOCK) { store(load().filter { it.ts < start }) }
    }

    companion object {
        private val LOCK = Any()
    }
}
