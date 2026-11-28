package com.dukaan.soundbox

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Entry(val id: Long, val ts: Long, val paise: Long, val app: String)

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

    private fun load(): MutableList<Entry> {
        val out = mutableListOf<Entry>()
        try {
            val arr = JSONArray(sp.getString("history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Entry(o.getLong("id"), o.getLong("ts"), o.getLong("paise"), o.optString("app", "")))
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun store(list: List<Entry>) {
        val arr = JSONArray()
        for (e in list.takeLast(300)) {
            arr.put(
                JSONObject().put("id", e.id).put("ts", e.ts).put("paise", e.paise).put("app", e.app)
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

    fun add(paise: Long, app: String) {
        synchronized(LOCK) {
            val list = load()
            val now = System.currentTimeMillis()
            list.add(Entry(now * 1000 + (list.size % 1000), now, paise, app))
            store(list)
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
