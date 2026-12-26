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

        const val DEFAULT_INSOLE =
            "Size 24-25 : Insole 15,0 cm\n" +
                "Size 26-27 : Insole 16,5 cm\n" +
                "Size 28-29 : Insole 17,5 cm\n" +
                "Size 30-31 : Insole 18,5 cm\n" +
                "Size 32-33 : Insole 20,0 cm\n" +
                "Size 34-35 : Insole 21,0 cm"
    }
}
