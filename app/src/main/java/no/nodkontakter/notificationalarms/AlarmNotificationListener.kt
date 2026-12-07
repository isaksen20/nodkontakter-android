package no.nodkontakter.notificationalarms

import android.app.Notification
import android.os.Process
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import no.nodkontakter.EmergencyApplication

/** Android alone can bind this service. Unselected apps are discarded before reading extras. */
class AlarmNotificationListener : NotificationListenerService() {
    private val app get() = application as EmergencyApplication
    override fun onListenerConnected() { app.notificationAlarms.connected.value = true }
    override fun onListenerDisconnected() { app.notificationAlarms.connected.value = false }
    override fun onDestroy() { app.notificationAlarms.connected.value = false; super.onDestroy() }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val state = app.notificationAlarms.current()
        if (!state.enabled || state.configurationError || sbn.packageName == packageName || sbn.user != Process.myUserHandle()) return
        if (state.rules.none { it.enabled && it.packageName == sbn.packageName }) return
        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = notification.extras
        val fields = listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT)
            .mapNotNull { key -> runCatching { extras.getCharSequence(key)?.toString() }.getOrNull() }.toMutableList()
        runCatching { extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.map { it.toString() } }.getOrNull()?.let(fields::addAll)
        val event = NotificationEnvelope(sbn.key, sbn.postTime, sbn.packageName, fields)
        app.scope.launch(Dispatchers.IO) {
            runCatching {
                val session = app.notificationAlarms.receive(event, packageName) ?: return@runCatching
                NotificationAlarmCommands.start(app, session)
            }.onFailure { app.notificationAlarms.playback.value = AlarmPlaybackStatus.FAILED }
        }
    }
    // Never enumerate activeNotifications on connection: old notifications must not be replayed.
}
