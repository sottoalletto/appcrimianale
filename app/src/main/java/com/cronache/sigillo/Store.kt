package com.cronache.sigillo

import android.content.Context
import java.time.LocalDate

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("sigillo", Context.MODE_PRIVATE)

    var bannedPackages: Set<String>
        get() = prefs.getStringSet("banned", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("banned", value).apply()

    var dailyLimitMinutes: Int
        get() = prefs.getInt("limitMinutes", 0)
        set(value) = prefs.edit().putInt("limitMinutes", value).apply()

    var lockUntilMillis: Long
        get() = prefs.getLong("lockUntil", 0L)
        set(value) = prefs.edit().putLong("lockUntil", value).apply()

    var sealSettings: Boolean
        get() = prefs.getBoolean("sealSettings", true)
        set(value) = prefs.edit().putBoolean("sealSettings", value).apply()

    fun isLocked(): Boolean = System.currentTimeMillis() < lockUntilMillis

    private fun usageKey(packageName: String) = "used_${LocalDate.now()}_$packageName"

    fun usedMillis(packageName: String): Long = prefs.getLong(usageKey(packageName), 0L)

    fun addUsed(packageName: String, millis: Long) {
        prefs.edit().putLong(usageKey(packageName), usedMillis(packageName) + millis).apply()
    }

    fun shouldBlock(packageName: String): Boolean {
        if (packageName !in bannedPackages) return false
        if (isLocked() || dailyLimitMinutes == 0) return true
        return usedMillis(packageName) >= dailyLimitMinutes * 60_000L
    }
}
