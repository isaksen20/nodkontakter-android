package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class EmergencyCallRuleEngineTest {
    private val one = "+4741234567"
    private val two = "+4791234567"
    private val zone = ZoneId.of("Europe/Oslo")
    private val base = ZonedDateTime.of(2026, 11, 23, 12, 0, 0, 0, zone)
    private val repeat = RuleConfiguration(global = GlobalRules(mode = RingMode.SECOND_CALL))
    private fun event(id: String?, ms: Long, time: ZonedDateTime = base, boot: Int = 4) = CallEvent(id, ms, time, boot)
    private fun evaluate(event: CallEvent, previous: RepeatState = RepeatState(), config: RuleConfiguration = repeat,
                         number: String = one, enabled: Boolean = true, audible: Boolean = false) =
        EmergencyCallRuleEngine().evaluate(enabled, setOf(one, two), number, "NO", audible, config, event, previous)
    @Test fun `default rules preserve every legacy decision`() {
        for (enabled in listOf(false, true)) for (audible in listOf(false, true)) {
            for (number in listOf(null, "", "private", "123", one, "41 23 45 67", two, "+442079460958")) {
                val legacy = IncomingCallRule().evaluate(enabled, setOf(one), number, "NO", audible)
                val current = EmergencyCallRuleEngine().evaluate(enabled, setOf(one), number, "NO", audible,
                    RuleConfiguration(), event("id", 1000))
                assertEquals("enabled=$enabled audible=$audible raw=$number", legacy.name, current.decision.name)
            }
        }
    }
    @Test fun `first waits second alerts third waits again`() {
        val a = evaluate(event("a", 1000)); assertEquals(RuleDecision.FIRST_CALL, a.decision)
        val b = evaluate(event("b", 2000), a.repeat); assertEquals(RuleDecision.ALERT, b.decision)
        val c = evaluate(event("c", 3000), b.repeat); assertEquals(RuleDecision.FIRST_CALL, c.decision)
    }
    @Test fun `all four intervals include exact endpoint and exclude later call`() {
        for (minutes in repeatIntervals) {
            val config = repeat.copy(global = repeat.global.copy(minutes = minutes))
            val first = evaluate(event("a", 1000), config = config)
            assertEquals(RuleDecision.ALERT, evaluate(event("b", 1000 + minutes * 60_000L), first.repeat, config).decision)
            assertEquals(RuleDecision.FIRST_CALL, evaluate(event("c", 1001 + minutes * 60_000L), first.repeat, config).decision)
        }
    }
    @Test fun `different numbers are never combined`() {
        val a = evaluate(event("a", 1000))
        val b = evaluate(event("b", 2000), a.repeat, number = two)
        assertEquals(RuleDecision.FIRST_CALL, b.decision)
        assertEquals(RuleDecision.ALERT, evaluate(event("c", 3000), b.repeat).decision)
    }
    @Test fun `duplicate event never advances count or restarts after alert`() {
        val a = evaluate(event("a", 1000))
        val duplicate = evaluate(event("a", 1500), a.repeat)
        assertEquals(RuleDecision.DUPLICATE, duplicate.decision)
        val b = evaluate(event("b", 2000), duplicate.repeat)
        assertEquals(RuleDecision.ALERT, b.decision)
        assertEquals(RuleDecision.DUPLICATE, evaluate(event("b", 2100), b.repeat).decision)
    }
    @Test fun `clock changes do not change repeat duration`() {
        val a = evaluate(event("a", 1000, base))
        for (time in listOf(base.plusYears(2), base.minusYears(2))) {
            assertEquals(RuleDecision.ALERT, evaluate(event("b", 2000, time), a.repeat).decision)
        }
    }
    @Test fun `reboot clears persisted attempts even when elapsed values overlap`() {
        val a = evaluate(event("a", 1000, boot = 4))
        assertEquals(RuleDecision.FIRST_CALL, evaluate(event("b", 2000, boot = 5), a.repeat).decision)
    }
    @Test fun `monotonic clock regression clears attempts`() {
        val a = evaluate(event("a", 2000))
        assertEquals(RuleDecision.FIRST_CALL, evaluate(event("b", 1000), a.repeat).decision)
    }
    @Test fun `missing call identity never counts as a second call`() {
        val a = evaluate(event("a", 1000))
        assertEquals(RuleDecision.UNIDENTIFIABLE_CALL, evaluate(event(null, 2000), a.repeat).decision)
        assertEquals(RuleDecision.ALERT, evaluate(event(null, 2000), config = RuleConfiguration()).decision)
    }
    @Test fun `disabled contact cannot alert or contribute to a pair`() {
        val config = repeat.copy(contacts = mapOf(one to ContactRules(enabled = false)))
        assertEquals(RuleDecision.CONTACT_DISABLED, evaluate(event("a", 1000), config = config).decision)
    }
    @Test fun `mode and interval inherit independently`() {
        val config = repeat.copy(global = repeat.global.copy(minutes = 3), contacts = mapOf(
            one to ContactRules(mode = RingMode.IMMEDIATE), two to ContactRules(minutes = 5)))
        assertEquals(RuleDecision.ALERT, evaluate(event("a", 1000), config = config).decision)
        val a = evaluate(event("b", 2000), config = config, number = two)
        assertEquals(RuleDecision.ALERT, evaluate(event("c", 242000), a.repeat, config, number = two).decision)
    }
    private fun quietConfig() = repeat.copy(global = repeat.global.copy(quietEnabled = true), periods = listOf(
        QuietPeriod("lunch", "Lunsj", setOf(DayOfWeek.MONDAY), LocalTime.of(12, 0), LocalTime.of(12, 5))))
    @Test fun `quiet takes priority and quiet calls never count afterwards`() {
        val config = quietConfig()
        val a = evaluate(event("a", 1000, base), config = config)
        assertEquals(RuleDecision.QUIET, a.decision)
        assertEquals(RuleDecision.FIRST_CALL, evaluate(event("b", 302000, base.plusMinutes(5)), a.repeat, config).decision)
    }
    @Test fun `a quiet period between two calls breaks the pair without an intervening call`() {
        val config = quietConfig()
        val a = evaluate(event("a", 1000, base.minusMinutes(1)), config = config)
        val b = evaluate(event("b", 421000, base.plusMinutes(6)), a.repeat, config)
        assertEquals(RuleDecision.FIRST_CALL, b.decision)
    }
    @Test fun `explicit ignore schedules permits contact while others are quiet`() {
        val config = quietConfig().copy(contacts = mapOf(one to ContactRules(mode = RingMode.IMMEDIATE, quietPolicy = QuietPolicy.NONE)))
        assertEquals(RuleDecision.ALERT, evaluate(event("a", 1000), config = config).decision)
        assertEquals(RuleDecision.QUIET, evaluate(event("b", 2000), config = config, number = two).decision)
    }
    @Test fun `manual schedule override applies to global and individual periods`() {
        val config = quietConfig().copy(global = GlobalRules(quietEnabled = true, ignoreQuiet = true),
            contacts = mapOf(one to ContactRules(quietPolicy = QuietPolicy.SELECTED, quietIds = setOf("lunch"))))
        assertEquals(RuleDecision.ALERT, evaluate(event("a", 1000), config = config).decision)
    }
    @Test fun `individual schedules work when global scheduling is off`() {
        val config = quietConfig().copy(global = GlobalRules(), contacts = mapOf(
            one to ContactRules(quietPolicy = QuietPolicy.SELECTED, quietIds = setOf("lunch"))))
        assertEquals(RuleDecision.QUIET, evaluate(event("a", 1000), config = config).decision)
        assertEquals(RuleDecision.ALERT, evaluate(event("b", 2000), config = config, number = two).decision)
    }
    @Test fun `normal ringtone remains normal when second call qualifies`() {
        val a = evaluate(event("a", 1000), audible = true)
        assertEquals(RuleDecision.FIRST_CALL, a.decision)
        assertEquals(RuleDecision.NORMAL_RINGING, evaluate(event("b", 2000), a.repeat, audible = true).decision)
    }
    @Test fun `changing configuration resets repeat attempts`() {
        val a = evaluate(event("a", 1000))
        assertEquals(RuleDecision.FIRST_CALL, evaluate(event("b", 2000), a.repeat,
            repeat.copy(global = repeat.global.copy(minutes = 5))).decision)
    }
    @Test fun `process recreation retains a valid pair through local encoding`() {
        val a = evaluate(event("a", 1000))
        val restored = RulesCodec.decodeRepeat(RulesCodec.encodeRepeat(a.repeat))
        assertEquals(RuleDecision.ALERT, evaluate(event("b", 2000), restored).decision)
    }
    @Test fun `expired transient event data is removed`() {
        val a = evaluate(event("a", 1000))
        val b = evaluate(event("b", MAX_REPEAT_MS + 2000), a.repeat)
        assertFalse("a" in b.repeat.seen)
        assertEquals(1, b.repeat.first.size)
    }
    @Test fun `disabling app clears repeat attempts`() {
        val a = evaluate(event("a", 1000))
        assertTrue(evaluate(event("b", 2000), a.repeat, enabled = false).repeat.first.isEmpty())
    }
    @Test fun `a quiet call clears an earlier first call`() {
        val config = quietConfig()
        val before = evaluate(event("a", 1000, base.minusMinutes(1)), config = config)
        val during = evaluate(event("b", 61000, base), before.repeat, config)
        assertTrue(during.repeat.first.isEmpty())
        assertEquals(RuleDecision.FIRST_CALL, evaluate(event("c", 361000, base.plusMinutes(5)), during.repeat, config).decision)
    }
    @Test fun `a paused schedule has no effect on immediate legacy behavior`() {
        val config = quietConfig().copy(global = GlobalRules(quietEnabled = true),
            periods = quietConfig().periods.map { it.copy(enabled = false) })
        assertEquals(RuleDecision.ALERT, evaluate(event("a", 1000), config = config).decision)
    }
    @Test fun `explicit inherited contact settings preserve immediate behavior`() {
        val config = RuleConfiguration(contacts = mapOf(one to ContactRules()))
        assertEquals(RuleDecision.ALERT, evaluate(event("a", 1000), config = config).decision)
        assertEquals(RuleDecision.NORMAL_RINGING, evaluate(event("b", 2000), config = config, audible = true).decision)
    }
}
