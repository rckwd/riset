package com.rckwd.srfriset.data

import android.content.Context

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ZERO hardcoded /exec URLs or API keys
    var urlExec: String
        get() = prefs.getString(KEY_URL_EXEC, "") ?: ""
        set(value) = prefs.edit().putString(KEY_URL_EXEC, value.trim()).apply()

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value.trim()).apply()

    var productLabel: String
        get() = prefs.getString(KEY_PRODUCT_LABEL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PRODUCT_LABEL, value.trim()).apply()

    var insoleTable: String
        get() = prefs.getString(KEY_INSOLE, DEFAULT_INSOLE) ?: DEFAULT_INSOLE
        set(value) = prefs.edit().putString(KEY_INSOLE, value).apply()

    var themeMode: ThemeMode
        get() {
            val raw = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
            return try {
                ThemeMode.valueOf(raw)
            } catch (_: Exception) {
                ThemeMode.DARK
            }
        }
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    val isConfigured: Boolean
        get() = urlExec.startsWith("https://")

    companion object {
        private const val PREFS_NAME = "srf_riset_studio_prefs"
        private const val KEY_URL_EXEC = "url_exec"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PRODUCT_LABEL = "product_label"
        private const val KEY_INSOLE = "insole_table"
        private const val KEY_THEME = "theme_mode"

        const val DEFAULT_INSOLE = ""
    }
}
