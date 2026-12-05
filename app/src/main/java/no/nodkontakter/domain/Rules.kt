package no.nodkontakter.domain

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

enum class RingMode { IMMEDIATE, SECOND_CALL }
enum class QuietPolicy { GLOBAL, SELECTED, NONE }
data class GlobalRules(
    val mode: RingMode = RingMode.IMMEDIATE,
    val minutes: Int = 10,
    val quietEnabled: Boolean = false,
    val ignoreQuiet: Boolean = false
)
data class ContactRules(
    val enabled: Boolean = true,
    val mode: RingMode? = null,
    val minutes: Int? = null,
    val quietPolicy: QuietPolicy = QuietPolicy.GLOBAL,
    val quietIds: Set<String> = emptySet(),
    val dailyQuiet: DailyQuietPeriod? = null
)
/** An optional daily window owned by one contact, independent of shared schedule selection. */
data class DailyQuietPeriod(val start: LocalTime, val end: LocalTime) {
    init { require(start.second == 0 && start.nano == 0 && end.second == 0 && end.nano == 0) }
    fun asPeriod() = QuietPeriod("contact-daily", "Egen stilleperiode · $start–$end", DayOfWeek.entries.toSet(), start, end)
}
data class QuietPeriod(
    val id: String,
    val name: String,
    val days: Set<DayOfWeek>,
    val start: LocalTime,
    val end: LocalTime,
    val enabled: Boolean = true
)
data class RuleConfiguration(
    val global: GlobalRules = GlobalRules(),
    val contacts: Map<String, ContactRules> = emptyMap(),
    val periods: List<QuietPeriod> = emptyList()
) {
    fun periodsFor(number: String): List<QuietPeriod> {
        if (global.ignoreQuiet) return emptyList()
        val contact = contacts[number] ?: ContactRules()
        val shared = when (contact.quietPolicy) {
            QuietPolicy.NONE -> emptyList()
            QuietPolicy.GLOBAL -> if (global.quietEnabled) periods else emptyList()
            QuietPolicy.SELECTED -> periods.filter { it.id in contact.quietIds }
        }.filter { it.enabled }
        return shared + listOfNotNull(contact.dailyQuiet?.asPeriod())
    }
    val usesLegacyDefaults: Boolean get() = this == RuleConfiguration()
}
data class CallEvent(val id: String?, val elapsed: Long, val time: ZonedDateTime, val boot: Int)
enum class RuleDecision {
    DISABLED, UNKNOWN_NUMBER, NOT_SELECTED, CONTACT_DISABLED, QUIET,
    FIRST_CALL, DUPLICATE, UNIDENTIFIABLE_CALL, NORMAL_RINGING, ALERT
}
data class RuleEvaluation(val decision: RuleDecision, val repeat: RepeatState)
val repeatIntervals = setOf(3, 5, 10, 15)
