package de.haushaltsbuch.expressive.i18n

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    private const val PREFS = "app_locale"
    private const val KEY = "language_tag"

    fun storedTag(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""

    fun setTag(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, tag)
            .apply()
    }

    fun apply(context: Context) {
        val locale = resolveLocale(context)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }

    fun wrap(context: Context): Context {
        val locale = resolveLocale(context)
        Locale.setDefault(locale)
        if (storedTag(context).isBlank()) return context
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    private fun resolveLocale(context: Context): Locale {
        val tag = storedTag(context)
        return if (tag.isBlank()) {
            context.resources.configuration.locales[0]
        } else {
            Locale.forLanguageTag(tag)
        }
    }
}

fun Application.installLocale() {
    LocaleHelper.apply(this)
}
