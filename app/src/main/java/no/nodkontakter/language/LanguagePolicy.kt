package no.nodkontakter.language

import java.util.Locale

/** Pure policy shared by first-run selection, settings and tests. */
object LanguagePolicy {
    val supported = linkedMapOf("nb" to "Norsk bokmål", "en" to "English", "de" to "Deutsch", "es" to "Español",
        "sv" to "Svenska", "da" to "Dansk", "fi" to "Suomi", "is" to "Íslenska", "pt" to "Português",
        "zh-Hans" to "中文（简体）", "ja" to "日本語", "fr" to "Français")
    fun isNorwegian(tag: String) = Locale.forLanguageTag(tag).language in setOf("nb", "nn", "no")
    fun resolve(tag: String): String = when (val language = Locale.forLanguageTag(tag).language) {
        "nb", "nn", "no" -> "nb"
        "zh" -> "zh-Hans"
        in supported -> language
        else -> "en"
    }
    fun selected(saved: String?, system: String) = if (saved == null || saved == "system") resolve(system) else resolve(saved)
    fun appName(system: String) = if (isNorwegian(system)) "Nødkontakter" else "Emergency contacts"
    fun needsFirstRun(completed: Boolean, existingData: Boolean) = !completed && !existingData
}
