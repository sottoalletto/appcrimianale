package com.cronache.sigillo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("sigillo", Context.MODE_PRIVATE)

    // Per ogni app 7 valori (lunedì..domenica): -1 = libera quel giorno, 0 = chiusa tutto il giorno, N = minuti concessi
    var rules: Map<String, IntArray>
        get() {
            val json = JSONObject(prefs.getString("rules", "{}") ?: "{}")
            val result = mutableMapOf<String, IntArray>()
            for (packageName in json.keys()) {
                val array = json.getJSONArray(packageName)
                result[packageName] = IntArray(7) { index -> array.optInt(index, -1) }
            }
            return result
        }
        set(value) {
            val json = JSONObject()
            value.forEach { (packageName, limits) -> json.put(packageName, JSONArray(limits.toList())) }
            prefs.edit().putString("rules", json.toString()).apply()
        }

    val bannedPackages: Set<String> get() = rules.keys

    var lockUntilMillis: Long
        get() = prefs.getLong("lockUntil", 0L)
        set(value) = prefs.edit().putLong("lockUntil", value).apply()

    var sealSettings: Boolean
        get() = prefs.getBoolean("sealSettings", true)
        set(value) = prefs.edit().putBoolean("sealSettings", value).apply()

    fun isLocked(): Boolean = System.currentTimeMillis() < lockUntilMillis

    fun todayIndex(): Int = LocalDate.now().dayOfWeek.value - 1

    fun limitToday(packageName: String): Int? = rules[packageName]?.get(todayIndex())

    // Il giuramento finisce a mezzanotte: days = 1 significa fino a mezzanotte di stasera
    fun midnightAfterDays(days: Int): Long =
        LocalDate.now().plusDays(days.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // Il consumo è legato alla data di oggi, quindi si azzera da solo a mezzanotte
    private fun usageKey(packageName: String) = "used_${LocalDate.now()}_$packageName"

    fun usedMillis(packageName: String): Long = prefs.getLong(usageKey(packageName), 0L)

    fun addUsed(packageName: String, millis: Long) {
        prefs.edit().putLong(usageKey(packageName), usedMillis(packageName) + millis).apply()
    }

    fun cleanOldUsage() {
        val todayPrefix = "used_${LocalDate.now()}_"
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("used_") && !it.startsWith(todayPrefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun shouldBlock(packageName: String): Boolean {
        val limits = rules[packageName] ?: return false
        if (isLocked()) return true
        val limitMinutes = limits[todayIndex()]
        if (limitMinutes < 0) return false
        if (limitMinutes == 0) return true
        return usedMillis(packageName) >= limitMinutes * 60_000L
    }
}
