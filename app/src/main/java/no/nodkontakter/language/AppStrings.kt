package no.nodkontakter.language

import android.content.Context
import androidx.annotation.StringRes

/** Application-owned resource access also works in workers and non-composable callbacks. */
object AppStrings {
    private lateinit var application: Context
    private var cached: Context? = null
    private var cacheKey = ""
    fun initialize(context: Context) { application = context.applicationContext; invalidate() }
    @Synchronized fun invalidate() { cached = null; cacheKey = "" }
    @Synchronized fun context(): Context {
        val key = AppLanguage.choice(application) + AppLanguage.systemTag() + application.resources.configuration.toString()
        if (cached == null || cacheKey != key) { cached = AppLanguage.wrap(application); cacheKey = key }
        return cached!!
    }
    fun get(@StringRes id: Int, vararg args: Any): String = context().getString(id, *args.map { it.toString() }.toTypedArray())
    fun english(@StringRes id: Int): String = AppLanguage.wrap(application, "en").getString(id)
}
fun text(@StringRes id: Int, vararg args: Any) = AppStrings.get(id, *args)

/** Only app-generated legacy status/log text enters this adapter; never contact names or user files. */
fun legacy(value: String): String = LegacyMessages.translate(value) { id, args -> AppStrings.get(id, *args) }
fun legacyLog(value: String): String = value.lines().joinToString("\n") { line ->
    val split = line.indexOf(" · ")
    if (split < 0) legacy(line) else line.take(split + 3) + legacy(line.substring(split + 3))
}
