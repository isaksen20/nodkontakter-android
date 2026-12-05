package no.nodkontakter.language

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/** Keep application/launcher resources on the system language; wrap only UI and translated text. */
object AppLanguage {
    private fun preferences(context: Context) = context.getSharedPreferences("language", Context.MODE_PRIVATE)
    fun systemTag(): String = Resources.getSystem().configuration.locales[0].toLanguageTag()
    fun choice(context: Context): String = preferences(context).getString("choice", "system") ?: "system"
    fun wrap(context: Context, explicit: String? = null): Context {
        val tag = explicit ?: LanguagePolicy.selected(choice(context), systemTag())
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList(Locale.forLanguageTag(tag)))
        configuration.setLayoutDirection(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(configuration)
    }
    fun firstRun(context: Context): Boolean {
        val completed = preferences(context).getBoolean("completed", false)
        val existing = java.io.File(context.filesDir, "datastore/emergency.preferences_pb").exists()
        if (!completed && existing) preferences(context).edit().putBoolean("completed", true).apply()
        return LanguagePolicy.needsFirstRun(completed, existing)
    }
    fun save(context: Context, tag: String): Boolean {
        require(tag == "system" || tag in LanguagePolicy.supported)
        val saved = preferences(context).edit().putString("choice", tag).putBoolean("completed", true).commit()
        if (saved) AppStrings.invalidate()
        return saved
    }
}
