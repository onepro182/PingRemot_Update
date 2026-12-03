// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

/** Ping Remot's own theme and language choice, kept in plain preferences. */
class UiPrefs private constructor(private val p: SharedPreferences) {
    /** "auto", "light", "dark" or "brand" (the fixed blue palette). */
    var theme: String
        get() = p.getString("theme", "auto") ?: "auto"
        set(v) = p.edit().putString("theme", v).apply()

    /** A language code, or "" to follow the phone. */
    var lang: String
        get() = p.getString("lang", "") ?: ""
        set(v) = p.edit().putString("lang", v).apply()

    companion object {
        fun of(context: Context) = UiPrefs(context.getSharedPreferences("pingremot_ui", Context.MODE_PRIVATE))

        /** [base] with the chosen language applied; unchanged when it follows the phone. */
        fun withLanguage(base: Context): Context {
            val lang = of(base).lang
            if (lang.isEmpty()) return base
            val locale = Locale.forLanguageTag(lang)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            return base.createConfigurationContext(config)
        }
    }
}

/** Picks the French wording when the app runs in French; used for the few texts that have no string resource. */
fun tr(en: String, fr: String): String = if (java.util.Locale.getDefault().language == "fr") fr else en
