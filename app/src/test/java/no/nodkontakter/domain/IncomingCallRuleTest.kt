package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test

class IncomingCallRuleTest {
    private val rule = IncomingCallRule()
    private val selected = "+4741234567"
    @Test fun `Norwegian national and international forms match`() {
        listOf("41 23 45 67", "+47 41234567", "0047 41234567").forEach {
            assertEquals(CallDecision.ALERT, rule.evaluate(true, setOf(selected), it, "NO", false))
        }
    }
    @Test fun `different countries with matching suffix do not match`() {
        val normalize = PhoneNumberNormalizer()
        val uk = normalize.normalize("+44 20 7946 0958", "NO")!!
        val us = normalize.normalize("+1 202 946 0958", "NO")!!
        assertNotEquals(uk, us)
        assertEquals(CallDecision.NOT_SELECTED, rule.evaluate(true, setOf(uk), us, "NO", false))
    }
    @Test fun `unknown invalid and extension numbers fail closed`() {
        listOf(null, "", "private", "123", "+4741234567 ext 12").forEach {
            assertEquals(CallDecision.UNKNOWN_NUMBER, rule.evaluate(true, setOf(selected), it, "NO", false))
        }
    }
    @Test fun `disabled app never alerts`() {
        assertEquals(CallDecision.DISABLED, rule.evaluate(false, setOf(selected), selected, "NO", false))
    }
    @Test fun `unselected caller never alerts`() {
        assertEquals(CallDecision.NOT_SELECTED, rule.evaluate(true, setOf(selected), "+4791234567", "NO", false))
    }
    @Test fun `normal audible ring avoids extra sound`() {
        assertEquals(CallDecision.NORMAL_RINGING, rule.evaluate(true, setOf(selected), selected, "NO", true))
    }
    @Test fun `each selected contact can alert`() {
        val contacts = setOf(selected, "+4791234567")
        contacts.forEach { assertEquals(CallDecision.ALERT, rule.evaluate(true, contacts, it, "NO", false)) }
    }
    @Test fun `empty contact list never alerts`() {
        assertEquals(CallDecision.NOT_SELECTED, rule.evaluate(true, emptySet(), selected, "NO", false))
    }
}
