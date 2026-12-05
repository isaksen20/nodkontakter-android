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
    val quietIds: Set<String> = emptySet()
)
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
        return when (contact.quietPolicy) {
            QuietPolicy.NONE -> emptyList()
            QuietPolicy.GLOBAL -> if (global.quietEnabled) periods else emptyList()
            QuietPolicy.SELECTED -> periods.filter { it.id in contact.quietIds }
        }.filter { it.enabled }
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
