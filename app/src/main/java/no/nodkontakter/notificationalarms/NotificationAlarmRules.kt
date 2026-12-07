package no.nodkontakter.notificationalarms

import java.security.MessageDigest
import java.util.UUID

private val receiptHashPattern = Regex("[a-f0-9]{64}")
private val sourcePackagePattern = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")

const val MAX_ALARM_RULES = 100
const val MAX_ALARM_RECEIPTS = 1024
const val ALARM_DURATION_MS = 10 * 60_000L
const val ALARM_TEST_DURATION_MS = 5_000L

/** All matching data is plain visible text; codes are literals, never regular expressions. */
data class NotificationAlarmRule(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appLabel: String,
    val code: String,
    val alarmText: String,
    val enabled: Boolean = true
) {
    init {
        require(UUID.fromString(id).toString() == id)
        require(packageName.length <= 255 && sourcePackagePattern.matches(packageName))
        require(appLabel.isNotBlank() && appLabel.length <= 160)
        require(code.isNotBlank() && code == code.trim() && code.length <= 200)
        require(alarmText.isNotBlank() && alarmText.length <= 500)
    }
}
data class NotificationEnvelope(
    val key: String, val postTime: Long, val packageName: String,
    val fields: List<String>, val groupSummary: Boolean = false, val ownProfile: Boolean = true
)
data class ActiveNotificationAlarm(
    val ruleId: String, val appLabel: String, val alarmText: String, val triggeredAt: Long, val test: Boolean = false
) {
    init {
        require(UUID.fromString(ruleId).toString() == ruleId)
        require(appLabel.isNotBlank() && appLabel.length <= 160)
        require(alarmText.isNotBlank() && alarmText.length <= 500 && triggeredAt >= 0)
    }
}
data class NotificationAlarmState(
    val enabled: Boolean = false,
    val rules: List<NotificationAlarmRule> = emptyList(),
    val receipts: List<String> = emptyList(),
    val active: List<ActiveNotificationAlarm> = emptyList(),
    val session: String? = null,
    val configurationError: Boolean = false
) {
    init {
        require(rules.size <= MAX_ALARM_RULES && rules.map { it.id }.distinct().size == rules.size)
        require(receipts.size <= MAX_ALARM_RECEIPTS && receipts.all { receiptHashPattern.matches(it) })
        require(active.size <= MAX_ALARM_RULES && active.map { it.ruleId }.distinct().size == active.size)
        require((session == null) == active.isEmpty())
        if (session != null) require(UUID.fromString(session).toString() == session)
    }
}
data class AlarmMatchResult(val state: NotificationAlarmState, val matched: Boolean)

object NotificationAlarmRules {
    fun accepts(state: NotificationAlarmState, event: NotificationEnvelope, ownPackage: String): List<NotificationAlarmRule> {
        if (!state.enabled || state.configurationError || event.packageName == ownPackage || event.groupSummary || !event.ownProfile) return emptyList()
        return state.rules.filter { it.enabled && it.packageName == event.packageName && event.fields.any { field -> field.contains(it.code) } }
    }
    /** Includes posting time so a genuinely new notification may reuse a Home Assistant tag. */
    fun receipt(event: NotificationEnvelope, ruleId: String): String {
        val value = "${event.key.length}:${event.key}:${event.postTime}:$ruleId"
        return MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
    fun receive(state: NotificationAlarmState, event: NotificationEnvelope, ownPackage: String, now: Long,
                newSession: () -> String = { UUID.randomUUID().toString() }): AlarmMatchResult {
        val matches = accepts(state, event, ownPackage).map { it to receipt(event, it.id) }.filter { it.second !in state.receipts }
        if (matches.isEmpty()) return AlarmMatchResult(state, false)
        val active = state.active.filterNot { it.test }.toMutableList()
        matches.forEach { (rule, _) ->
            if (active.none { it.ruleId == rule.id }) active += ActiveNotificationAlarm(rule.id, rule.appLabel, rule.alarmText, now)
        }
        return AlarmMatchResult(state.copy(receipts = (state.receipts + matches.map { it.second }).takeLast(MAX_ALARM_RECEIPTS),
            active = active, session = state.session ?: newSession()), true)
    }
    fun stop(state: NotificationAlarmState, expectedSession: String): NotificationAlarmState =
        if (state.session == expectedSession) state.copy(active = emptyList(), session = null) else state
}

enum class AlarmTimeoutAction { IGNORE, STOP_TEST, PROMOTE_REAL_ALARM, KEEP_PENDING }
object NotificationAlarmTimeout {
    /** The store can receive a real alert before the service's next start command is delivered. */
    fun decide(state: NotificationAlarmState, playingSession: String?, testOnly: Boolean): AlarmTimeoutAction = when {
        state.active.isEmpty() || state.session != playingSession -> AlarmTimeoutAction.IGNORE
        testOnly && state.active.any { !it.test } -> AlarmTimeoutAction.PROMOTE_REAL_ALARM
        testOnly -> AlarmTimeoutAction.STOP_TEST
        else -> AlarmTimeoutAction.KEEP_PENDING
    }
}
