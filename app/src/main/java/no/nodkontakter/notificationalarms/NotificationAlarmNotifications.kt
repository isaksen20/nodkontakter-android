package no.nodkontakter.notificationalarms

import android.app.*
import android.content.Context
import android.content.Intent
import android.net.Uri
import no.nodkontakter.R
import no.nodkontakter.language.text

object NotificationAlarmNotifications {
    const val CHANNEL = "notification_triggered_alarms"
    const val ID = 7501
    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, text(R.string.alarm_title), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null); enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            })
    }
    fun build(context: Context, state: NotificationAlarmState, playing: Boolean, fullScreen: Boolean = true): Notification {
        createChannel(context)
        val session = requireNotNull(state.session)
        val open = PendingIntent.getActivity(context, 7501,
            Intent(context, NotificationAlarmActivity::class.java).setData(Uri.parse("emergency-alarm:$session"))
                .putExtra(NotificationAlarmCommands.SESSION, session)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getBroadcast(context, 7502,
            Intent(context, NotificationAlarmStopReceiver::class.java).setData(Uri.parse("emergency-alarm-stop:$session"))
                .putExtra(NotificationAlarmCommands.SESSION, session), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val messages = state.active.joinToString("\n\n") { it.alarmText }
        val builder = Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(text(if (state.active.all { it.test }) R.string.alarm_test else R.string.alarm_title))
            .setContentText(if (playing) state.active.first().alarmText else text(R.string.alarm_pending))
            .setStyle(Notification.BigTextStyle().bigText(messages)).setContentIntent(open)
            .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, text(R.string.alarm_stop), stop).build())
        if (playing && fullScreen && NotificationAlarmAccess.fullScreen(context)) builder.setFullScreenIntent(open, true)
        return builder.build()
    }
    fun pending(context: Context, state: NotificationAlarmState) {
        if (state.active.isEmpty() || !NotificationAlarmAccess.notifications(context)) return
        runCatching { context.getSystemService(NotificationManager::class.java).notify(ID, build(context, state, false)) }
    }
    fun cancel(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)
}
