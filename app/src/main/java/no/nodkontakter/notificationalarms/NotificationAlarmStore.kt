package no.nodkontakter.notificationalarms

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.UUID

enum class AlarmPlaybackStatus { IDLE, STARTING, PLAYING, FAILED, TIMED_OUT }
class NotificationAlarmStore(context: Context) {
    private val preferences = context.getSharedPreferences("notification_alarms", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(runCatching {
        preferences.getString("state", null)?.let(NotificationAlarmCodec::decode) ?: NotificationAlarmState()
    }.getOrElse { NotificationAlarmState(configurationError = true) })
    val state = mutable.asStateFlow()
    val connected = MutableStateFlow(false)
    val audioFallback = MutableStateFlow(false)
    val playback = MutableStateFlow(AlarmPlaybackStatus.IDLE)
    fun current() = mutable.value
    @Synchronized private fun persist(next: NotificationAlarmState, alarmEvent: Boolean = false) {
        val saved = try { preferences.edit().putString("state", NotificationAlarmCodec.encode(next)).commit() }
            catch (failure: Exception) { if (!alarmEvent) throw failure else false }
        // A live alarm/acknowledgement stays effective in memory even if storage is full.
        if (!saved && !alarmEvent) throw IOException("Alarm preferences not saved")
        mutable.value = next
    }
    @Synchronized fun saveRule(rule: NotificationAlarmRule) {
        val old = current(); check(!old.configurationError)
        persist(old.copy(rules = if (old.rules.any { it.id == rule.id }) old.rules.map { if (it.id == rule.id) rule else it } else old.rules + rule))
    }
    @Synchronized fun deleteRule(id: String) { val old = current(); check(!old.configurationError); persist(old.copy(rules = old.rules.filterNot { it.id == id })) }
    @Synchronized fun enabled(value: Boolean) { val old = current(); check(!old.configurationError); persist(old.copy(enabled = value)) }
    @Synchronized fun receive(event: NotificationEnvelope, ownPackage: String): String? {
        val result = NotificationAlarmRules.receive(current(), event, ownPackage, System.currentTimeMillis())
        if (!result.matched) return null
        persist(result.state, alarmEvent = true)
        return result.state.session
    }
    @Synchronized fun test(rule: NotificationAlarmRule): String {
        val old = current(); check(!old.configurationError && old.active.isEmpty())
        val session = UUID.randomUUID().toString()
        persist(old.copy(active = listOf(ActiveNotificationAlarm(rule.id, rule.appLabel, rule.alarmText, System.currentTimeMillis(), test = true)), session = session))
        return session
    }
    @Synchronized fun stop(session: String): Boolean {
        val old = current(); val next = NotificationAlarmRules.stop(old, session)
        if (next == old) return false
        persist(next, alarmEvent = true); return true
    }
    @Synchronized fun reset() { persist(NotificationAlarmState()); playback.value = AlarmPlaybackStatus.IDLE }
}
