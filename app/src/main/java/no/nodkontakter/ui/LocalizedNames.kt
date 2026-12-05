package no.nodkontakter.ui

import no.nodkontakter.R
import no.nodkontakter.domain.*
import no.nodkontakter.language.text

/** Names typed by users are kept as entered; only built-in defaults are localized. */
internal fun toneName(tone: ToneSelection) = when {
    tone.fileName == null -> text(R.string.message_280)
    tone.name == "Valgt ringetone" -> text(R.string.message_281) // Old app-generated missing-title fallback.
    else -> tone.name
}
internal fun periodName(period: QuietPeriod): String = if (period.id == "contact-daily")
    text(R.string.message_282, period.start, period.end) else period.name
