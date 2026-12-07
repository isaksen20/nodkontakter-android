package no.nodkontakter.notificationalarms

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class NotificationAlarmRulesTest {
    private val own = "no.nodkontakter"
    private val source = "io.homeassistant.companion.android"
    private val fire = NotificationAlarmRule(packageName = source, appLabel = "Home Assistant", code = "EC_FIRE_A4C9", alarmText = "BRANN I BOLIGEN")
    private val intrusion = NotificationAlarmRule(packageName = source, appLabel = "Home Assistant", code = "EC_INTRUSION_B8D1", alarmText = "INNBRUDDSALARM")
    private val configured = NotificationAlarmState(enabled = true, rules = listOf(fire, intrusion))
    private fun event(text: String = fire.code, pkg: String = source, key: String = "notification-key", time: Long = 1000) =
        NotificationEnvelope(key, time, pkg, listOf("Home Assistant", text))
    private fun receive(state: NotificationAlarmState = configured, event: NotificationEnvelope = event()) =
        NotificationAlarmRules.receive(state, event, own, 2000)

    @Test fun `new installations do not monitor notifications`() { assertFalse(receive(NotificationAlarmState()).matched) }
    @Test fun `the source package must match even if app names and text look identical`() {
        assertFalse(receive(event = event(pkg = "other.app")).matched)
        assertTrue(receive().matched)
    }
    @Test fun `codes are case-sensitive literal substrings`() {
        assertFalse(receive(event = event(fire.code.lowercase())).matched)
        assertTrue(receive(event = event("Prefix ${fire.code} smoke detected")).matched)
    }
    @Test fun `regular expression characters are treated literally`() {
        val rule = fire.copy(code = "[FIRE].+")
        val state = configured.copy(rules = listOf(rule))
        assertFalse(receive(state, event("FIRE!!!")).matched)
        assertTrue(receive(state, event("test [FIRE].+ now")).matched)
    }
    @Test fun `a code must be entirely inside one visible text field`() {
        assertFalse(receive(event = event().copy(fields = listOf("EC_FIRE_", "A4C9"))).matched)
        assertTrue(receive(event = event().copy(fields = listOf("Other title", "expanded ${fire.code}"))).matched)
    }
    @Test fun `Unicode text can be used as a literal code`() {
        val rule = fire.copy(code = "BRANN🔥")
        assertTrue(receive(configured.copy(rules = listOf(rule)), event("Varsel BRANN🔥 nå")).matched)
    }
    @Test fun `own notifications summary notifications and other profiles cannot trigger alarms`() {
        assertFalse(receive(configured.copy(rules = listOf(fire.copy(packageName = own))), event(pkg = own)).matched)
        assertFalse(receive(event = event().copy(groupSummary = true)).matched)
        assertFalse(receive(event = event().copy(ownProfile = false)).matched)
    }
    @Test fun `global off rule off and corrupt settings all fail closed`() {
        assertFalse(receive(configured.copy(enabled = false)).matched)
        assertFalse(receive(configured.copy(rules = listOf(fire.copy(enabled = false)))).matched)
        assertFalse(receive(configured.copy(configurationError = true)).matched)
    }
    @Test fun `one notification can activate independent fire and intrusion messages`() {
        val result = receive(event = event("${fire.code} ${intrusion.code}"))
        assertEquals(listOf(fire.alarmText, intrusion.alarmText), result.state.active.map { it.alarmText })
        assertEquals(2, result.state.receipts.size)
    }
    @Test fun `custom alarm text is used rather than incoming notification content`() {
        val result = receive(event = event("${fire.code} PRIVATE ORIGINAL BODY"))
        assertEquals(fire.alarmText, result.state.active.single().alarmText)
        assertFalse(NotificationAlarmCodec.encode(result.state).contains("PRIVATE ORIGINAL BODY"))
    }
    @Test fun `identical callbacks do not repeat or add an alarm`() {
        val first = receive()
        val duplicate = receive(first.state)
        assertFalse(duplicate.matched)
        assertEquals(first.state, duplicate.state)
    }
    @Test fun `new posting time permits a fresh alarm when Home Assistant reuses a tag`() {
        val first = receive()
        val fresh = receive(first.state, event(time = 3000))
        assertTrue(fresh.matched)
        assertEquals(1, fresh.state.active.size)
        assertEquals(first.state.session, fresh.state.session)
        assertEquals(2, fresh.state.receipts.size)
    }
    @Test fun `a second trigger does not replace an already active fire alarm`() {
        val fireAlarm = receive()
        val both = receive(fireAlarm.state, event(intrusion.code, key = "intrusion-key"))
        assertEquals(setOf(fire.alarmText, intrusion.alarmText), both.state.active.map { it.alarmText }.toSet())
        assertEquals(fireAlarm.state.session, both.state.session)
    }
    @Test fun `stopping clears active alarms but retains duplicate protection`() {
        val first = receive().state
        val stopped = NotificationAlarmRules.stop(first, first.session!!)
        assertTrue(stopped.active.isEmpty()); assertNull(stopped.session)
        assertFalse(receive(stopped).matched)
    }
    @Test fun `a later real notification rings again after an acknowledged alarm`() {
        val first = receive().state
        val stopped = NotificationAlarmRules.stop(first, first.session!!)
        val next = receive(stopped, event(time = 3000))
        assertTrue(next.matched); assertNotEquals(first.session, next.state.session)
    }
    @Test fun `a stale stop notification cannot acknowledge a newer alarm`() {
        val first = receive().state
        val stopped = NotificationAlarmRules.stop(first, first.session!!)
        val next = receive(stopped, event(time = 3000)).state
        assertEquals(next, NotificationAlarmRules.stop(next, first.session!!))
    }
    @Test fun `a real fire notification replaces a test for the same rule`() {
        val state = configured.copy(active = listOf(ActiveNotificationAlarm(fire.id, fire.appLabel, fire.alarmText, 1, test = true)), session = UUID.randomUUID().toString())
        val result = receive(state)
        assertTrue(result.matched)
        assertFalse(result.state.active.single().test)
    }
    @Test fun `tests for other rules cannot make a real alarm auto-stop as a test`() {
        val state = configured.copy(active = listOf(ActiveNotificationAlarm(intrusion.id, intrusion.appLabel, intrusion.alarmText, 1, test = true)), session = UUID.randomUUID().toString())
        val result = receive(state)
        assertEquals(listOf(fire.id), result.state.active.map { it.ruleId })
        assertTrue(result.state.active.none { it.test })
    }
    @Test fun `receipts persist as hashes rather than notification keys or contents`() {
        val hash = NotificationAlarmRules.receipt(event(key = "PRIVATE TAG", text = "PRIVATE BODY"), fire.id)
        assertTrue(Regex("[a-f0-9]{64}").matches(hash))
        assertFalse(hash.contains("PRIVATE"))
    }
    @Test fun `active alarm snapshots survive rule editing or deletion until explicitly stopped`() {
        val first = receive().state
        val edited = first.copy(rules = listOf(fire.copy(alarmText = "Changed")))
        assertEquals(fire.alarmText, edited.active.single().alarmText)
        assertEquals(first.active, edited.copy(rules = emptyList()).active)
    }
    @Test fun `multiple rules active alerts and receipts survive a process restart`() {
        val state = receive(event = event("${fire.code} ${intrusion.code}")).state
        assertEquals(state, NotificationAlarmCodec.decode(NotificationAlarmCodec.encode(state)))
        assertFalse(receive(NotificationAlarmCodec.decode(NotificationAlarmCodec.encode(state))).matched)
    }
    @Test fun `empty settings round-trip without activating monitoring`() {
        assertEquals(NotificationAlarmState(), NotificationAlarmCodec.decode(NotificationAlarmCodec.encode(NotificationAlarmState())))
    }
    @Test fun `broken unknown-version or truncated data is rejected`() {
        val valid = NotificationAlarmCodec.encode(receive().state)
        for (bad in listOf("{}", "not json", valid.dropLast(10), valid.replace("\"schema\":1", "\"schema\":2")))
            assertTrue(runCatching { NotificationAlarmCodec.decode(bad) }.isFailure)
    }
    @Test fun `empty or invalid rule fields cannot become broad accidental matches`() {
        assertTrue(runCatching { fire.copy(code = "") }.isFailure)
        assertTrue(runCatching { fire.copy(code = " ") }.isFailure)
        assertTrue(runCatching { fire.copy(alarmText = "") }.isFailure)
        assertTrue(runCatching { fire.copy(packageName = "") }.isFailure)
        assertTrue(runCatching { fire.copy(code = "x".repeat(201)) }.isFailure)
        assertTrue(runCatching { fire.copy(id = "bad-id") }.isFailure)
    }
    @Test fun `duplicate rule identities and oversized configurations are rejected`() {
        assertTrue(runCatching { configured.copy(rules = listOf(fire, fire)) }.isFailure)
        assertTrue(runCatching { configured.copy(rules = List(101) { fire.copy(id = UUID.randomUUID().toString()) }) }.isFailure)
    }
    @Test fun `receipt history is bounded without dropping current active alarms`() {
        var state = configured
        for (index in 0..MAX_ALARM_RECEIPTS + 3) state = receive(state, event(time = index.toLong())).state
        assertEquals(MAX_ALARM_RECEIPTS, state.receipts.size)
        assertEquals(1, state.active.size)
        assertFalse(receive(state, event(time = (MAX_ALARM_RECEIPTS + 3).toLong())).matched)
    }
    @Test fun `real notification arriving at test timeout is promoted before the next service command`() {
        val session = UUID.randomUUID().toString()
        val test = configured.copy(active = listOf(ActiveNotificationAlarm(fire.id, fire.appLabel, fire.alarmText, 1, true)), session = session)
        val realAlreadyReceived = receive(test).state
        assertEquals(AlarmTimeoutAction.PROMOTE_REAL_ALARM, NotificationAlarmTimeout.decide(realAlreadyReceived, session, testOnly = true))
    }
    @Test fun `an ordinary five-second test times out only as a test`() {
        val session = UUID.randomUUID().toString()
        val test = configured.copy(active = listOf(ActiveNotificationAlarm(fire.id, fire.appLabel, fire.alarmText, 1, true)), session = session)
        assertEquals(AlarmTimeoutAction.STOP_TEST, NotificationAlarmTimeout.decide(test, session, true))
    }
    @Test fun `real alarm timeout retains the alert for user acknowledgement`() {
        val state = receive().state
        assertEquals(AlarmTimeoutAction.KEEP_PENDING, NotificationAlarmTimeout.decide(state, state.session, false))
        assertEquals(1, state.active.size)
    }
    @Test fun `an old timeout never changes a new alarm session`() {
        val state = receive().state
        assertEquals(AlarmTimeoutAction.IGNORE, NotificationAlarmTimeout.decide(state, UUID.randomUUID().toString(), true))
        assertEquals(AlarmTimeoutAction.IGNORE, NotificationAlarmTimeout.decide(state, UUID.randomUUID().toString(), false))
    }
    @Test fun `a timeout after stop acknowledgement has no effect`() {
        val state = receive().state
        val stopped = NotificationAlarmRules.stop(state, state.session!!)
        assertEquals(AlarmTimeoutAction.IGNORE, NotificationAlarmTimeout.decide(stopped, state.session, true))
    }

}
