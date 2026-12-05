package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class RulesCodecTest {
    @Test fun `empty settings decode to the exact legacy defaults`() {
        assertEquals(RuleConfiguration(), RulesCodec.decode(RulesCodec.encode(RuleConfiguration())))
        assertTrue(RuleConfiguration().usesLegacyDefaults)
    }
    @Test fun `individual rules and schedules survive restart`() {
        val configuration = RuleConfiguration(GlobalRules(RingMode.SECOND_CALL, 5, true),
            mapOf("+4741234567" to ContactRules(false, RingMode.IMMEDIATE, 3, QuietPolicy.SELECTED, setOf("night"))),
            listOf(QuietPeriod("night", "Natt – æøå", setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), LocalTime.of(23, 0), LocalTime.of(8, 0))))
        assertEquals(configuration, RulesCodec.decode(RulesCodec.encode(configuration)))
    }
    @Test fun `damaged rules are rejected rather than silently permitting calls`() {
        for (invalid in listOf("", "not base64", RulesCodec.encode(RuleConfiguration()).dropLast(8))) {
            assertTrue(runCatching { RulesCodec.decode(invalid) }.isFailure)
        }
    }
    @Test fun `unsupported repeat intervals are rejected`() {
        assertTrue(runCatching { RulesCodec.decode(RulesCodec.encode(RuleConfiguration(global = GlobalRules(minutes = 2)))) }.isFailure)
    }
    @Test fun `duplicate callbacks do not interrupt the existing audio session`() {
        val registry = CallEventRegistry()
        assertTrue(registry.accept("same", 1000))
        assertFalse(registry.accept("same", 2000))
        assertTrue(registry.accept("other", 3000))
        assertTrue(registry.accept("same", MAX_REPEAT_MS + 2000))
    }
    @Test fun `empty call identity is not mistaken for a duplicate`() {
        val registry = CallEventRegistry()
        assertTrue(registry.accept(null, 1000)); assertTrue(registry.accept(null, 2000))
    }
}
