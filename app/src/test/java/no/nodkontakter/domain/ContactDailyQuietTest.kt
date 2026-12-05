package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ContactDailyQuietTest {
    private val one = "+4741234567"
    private val two = "+4791234567"
    private val zone = ZoneId.of("Europe/Oslo")
    private val night = DailyQuietPeriod(LocalTime.of(22, 0), LocalTime.of(7, 0))
    private val config = RuleConfiguration(contacts = mapOf(one to ContactRules(dailyQuiet = night)))
    private fun time(clock: String, date: String = "2026-11-23") = ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(clock), zone)
    private fun call(clock: String, number: String = one, rules: RuleConfiguration = config,
                     previous: RepeatState = RepeatState(), elapsed: Long = 1000, date: String = "2026-11-23") =
        EmergencyCallRuleEngine().evaluate(true, setOf(one, two), number, "NO", false, rules,
            CallEvent("call-$elapsed", elapsed, time(clock, date), 1), previous)

    @Test fun `daily night window affects only its owner including exact boundaries`() {
        for ((clock, decision) in listOf("21:59" to RuleDecision.ALERT, "22:00" to RuleDecision.QUIET,
            "23:59" to RuleDecision.QUIET, "00:00" to RuleDecision.QUIET, "06:59" to RuleDecision.QUIET, "07:00" to RuleDecision.ALERT)) {
            assertEquals(clock, decision, call(clock).decision)
            assertEquals(clock, RuleDecision.ALERT, call(clock, number = two).decision)
        }
    }
    @Test fun `daytime windows are limited to the chosen hours`() {
        val rules = config.copy(contacts = mapOf(one to ContactRules(dailyQuiet = DailyQuietPeriod(LocalTime.of(9, 0), LocalTime.of(16, 0)))))
        assertEquals(RuleDecision.ALERT, call("08:59", rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("09:00", rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("15:59", rules = rules).decision)
        assertEquals(RuleDecision.ALERT, call("16:00", rules = rules).decision)
    }
    @Test fun `contact window applies on every weekday including weekend and midnight week boundary`() {
        for (day in 23..29) {
            assertEquals(RuleDecision.QUIET, call("02:00", date = "2026-11-$day").decision)
            assertEquals(RuleDecision.QUIET, call("23:00", date = "2026-11-$day").decision)
        }
    }
    @Test fun `equal times mean a full daily window without gaps`() {
        val rules = config.copy(contacts = mapOf(one to ContactRules(dailyQuiet = DailyQuietPeriod(LocalTime.of(7, 0), LocalTime.of(7, 0)))))
        for (clock in listOf("00:00", "06:59", "07:00", "12:00", "23:59")) assertEquals(RuleDecision.QUIET, call(clock, rules = rules).decision)
    }
    @Test fun `each contact can own a different independent window`() {
        val rules = config.copy(contacts = config.contacts + (two to ContactRules(dailyQuiet = DailyQuietPeriod(LocalTime.of(9, 0), LocalTime.of(16, 0)))))
        assertEquals(RuleDecision.ALERT, call("12:00", rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("12:00", number = two, rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("23:00", rules = rules).decision)
        assertEquals(RuleDecision.ALERT, call("23:00", number = two, rules = rules).decision)
    }
    @Test fun `contact window still works with shared schedules disabled or ignored by contact`() {
        for (policy in QuietPolicy.entries) {
            val rules = config.copy(contacts = mapOf(one to ContactRules(quietPolicy = policy, dailyQuiet = night)))
            assertEquals(RuleDecision.QUIET, call("23:00", rules = rules).decision)
        }
    }
    @Test fun `shared and personal windows both apply while manual override still bypasses both`() {
        val shared = QuietPeriod("lunch", "Lunsj", DayOfWeek.entries.toSet(), LocalTime.of(12, 0), LocalTime.of(13, 0))
        val rules = config.copy(global = GlobalRules(quietEnabled = true), periods = listOf(shared))
        assertEquals(RuleDecision.QUIET, call("12:00", rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("23:00", rules = rules).decision)
        assertEquals(RuleDecision.QUIET, call("12:00", number = two, rules = rules).decision)
        val override = rules.copy(global = rules.global.copy(ignoreQuiet = true))
        assertEquals(RuleDecision.ALERT, call("12:00", rules = override).decision)
        assertEquals(RuleDecision.ALERT, call("23:00", rules = override).decision)
    }
    @Test fun `quiet calls do not count towards a second call after window ends`() {
        val rules = config.copy(global = GlobalRules(mode = RingMode.SECOND_CALL))
        val quiet = call("06:59", rules = rules)
        assertEquals(RuleDecision.QUIET, quiet.decision)
        val first = call("07:00", rules = rules, previous = quiet.repeat, elapsed = 61_000)
        assertEquals(RuleDecision.FIRST_CALL, first.decision)
        assertEquals(RuleDecision.ALERT, call("07:01", rules = rules, previous = first.repeat, elapsed = 121_000).decision)
    }
    @Test fun `removing own window restores ordinary rules without changing others`() {
        val disabled = config.copy(contacts = mapOf(one to ContactRules()))
        assertEquals(RuleDecision.ALERT, call("23:00", rules = disabled).decision)
        assertEquals(RuleDecision.ALERT, call("23:00", number = two, rules = disabled).decision)
        assertTrue(RuleConfiguration().usesLegacyDefaults)
    }
    @Test fun `personal windows survive persistence with unrelated rules intact`() {
        val rules = config.copy(global = GlobalRules(mode = RingMode.SECOND_CALL, minutes = 5),
            contacts = config.contacts + (two to ContactRules(enabled = false, quietPolicy = QuietPolicy.NONE)))
        assertEquals(rules, RulesCodec.decode(RulesCodec.encode(rules)))
        val encoded = RulesCodec.encode(rules)
        assertTrue(runCatching { RulesCodec.decode(encoded.dropLast(8)) }.isFailure)
    }
    @Test fun `released 0_7 data loads unchanged and keeps the original storage bytes`() {
        val fixture = javaClass.getResource("/rules-0.7-v1.txt")!!.readText().trim()
        val restored = RulesCodec.decode(fixture)
        assertEquals(GlobalRules(RingMode.SECOND_CALL, 5, true, false), restored.global)
        assertEquals(ContactRules(false, RingMode.IMMEDIATE, 3, QuietPolicy.SELECTED, setOf("night")), restored.contacts[one])
        assertEquals(ContactRules(quietPolicy = QuietPolicy.NONE), restored.contacts[two])
        assertTrue(restored.contacts.values.all { it.dailyQuiet == null })
        assertEquals(fixture, RulesCodec.encode(restored))
        val extended = restored.copy(contacts = restored.contacts + (one to restored.contacts.getValue(one).copy(dailyQuiet = night)))
        assertEquals(extended, RulesCodec.decode(RulesCodec.encode(extended)))
        assertEquals(restored.periods, extended.periods)
    }
    @Test fun `subminute values cannot enter the persisted contact time window`() {
        assertTrue(runCatching { DailyQuietPeriod(LocalTime.of(22, 0, 1), LocalTime.of(7, 0)) }.isFailure)
    }
}
