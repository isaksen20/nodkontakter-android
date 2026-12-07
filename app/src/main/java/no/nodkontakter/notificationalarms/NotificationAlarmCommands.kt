package no.nodkontakter.notificationalarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import no.nodkontakter.EmergencyApplication

object NotificationAlarmCommands {
    const val SESSION = "alarm_session"
    const val RESTART = "restart_alarm"
    fun start(context: Context, session: String, restart: Boolean = false) {
        val app = context.applicationContext as EmergencyApplication
        app.scope.launch(Dispatchers.Main.immediate) {
            if (app.notificationAlarms.current().session != session) return@launch
            if (app.notificationAlarms.playback.value != AlarmPlaybackStatus.PLAYING)
                app.notificationAlarms.playback.value = AlarmPlaybackStatus.STARTING
            try {
                context.startForegroundService(Intent(context, NotificationAlarmService::class.java)
                    .putExtra(SESSION, session).putExtra(RESTART, restart))
            } catch (_: Exception) {
                app.notificationAlarms.playback.value = AlarmPlaybackStatus.FAILED
                NotificationAlarmNotifications.pending(context, app.notificationAlarms.current())
            }
        }
    }
    fun stop(context: Context, session: String) {
        val app = context.applicationContext as EmergencyApplication
        app.scope.launch(Dispatchers.Main.immediate) {
            if (app.notificationAlarms.current().session != session) return@launch
            // A storage failure must never prevent the user's stop action from silencing audio.
            runCatching { app.notificationAlarms.stop(session) }
            context.stopService(Intent(context, NotificationAlarmService::class.java))
            NotificationAlarmNotifications.cancel(context)
            app.notificationAlarms.playback.value = AlarmPlaybackStatus.IDLE
            app.notificationAlarms.audioFallback.value = false
            app.scope.launch(Dispatchers.IO) { runCatching { app.notificationAlarmAudio.pruneUnused() } }
        }
    }
}
class NotificationAlarmStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(NotificationAlarmCommands.SESSION)?.let { NotificationAlarmCommands.stop(context, it) }
    }
}
