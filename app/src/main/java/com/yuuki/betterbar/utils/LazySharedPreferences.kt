package com.yuuki.betterbar.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberSharedPreferences(): SharedPreferences {
    val context = LocalContext.current
    return remember {
        openModulePrefs(context)
    }
}

/**
 * Con LSPosed/Vector activo (xposedsharedprefs=true) MODE_WORLD_READABLE esta permitido y los
 * ajustes quedan accesibles para SystemUI. Sin el framework lanza SecurityException.
 */
fun openModulePrefs(context: Context): SharedPreferences = try {
    @Suppress("DEPRECATION")
    context.getSharedPreferences("statusforge_prefs", Context.MODE_WORLD_READABLE)
} catch (e: SecurityException) {
    context.getSharedPreferences("statusforge_prefs", Context.MODE_PRIVATE)
}

fun isXposedPrefsAvailable(context: Context): Boolean = try {
    @Suppress("DEPRECATION")
    context.getSharedPreferences("statusforge_prefs", Context.MODE_WORLD_READABLE)
    true
} catch (e: SecurityException) {
    false
}

fun SharedPreferences.putBoolean(key: String, value: Boolean) {
    edit().putBoolean(key, value).apply()
}

fun SharedPreferences.putInt(key: String, value: Int) {
    edit().putInt(key, value).apply()
}