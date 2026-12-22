package com.yuuki.betterbar.utils

import de.robv.android.xposed.XSharedPreferences

class XPSharedPreferences {
    private val prefs: XSharedPreferences = XSharedPreferences("com.elkin.statusforge", "statusforge_prefs")

    init {
        try { prefs.reload() } catch (_: Throwable) { }
    }

    val readable: Boolean
        get() = try { prefs.file.canRead() } catch (_: Throwable) { false }

    fun getValue(key: String): Boolean = try {
        prefs.getBoolean(key, false)
    } catch (_: Throwable) {
        false
    }

    fun getInt(key: String, default: Int = 0): Int = try {
        prefs.getInt(key, default)
    } catch (_: Throwable) {
        default
    }

    fun getString(key: String, default: String = ""): String = try {
        prefs.getString(key, default) ?: default
    } catch (_: Throwable) {
        default
    }

    fun dump(): String = try {
        prefs.all.filterValues { it == true }.keys.joinToString(",")
    } catch (t: Throwable) {
        "error: $t"
    }
}
