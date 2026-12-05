package no.nodkontakter.updates

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import no.nodkontakter.BuildConfig
import no.nodkontakter.R
import no.nodkontakter.ui.MainActivity

object UpdateNotifications {
    const val SHOW_UPDATES = "no.nodkontakter.SHOW_UPDATES"
    const val INSTALL_READY = "no.nodkontakter.INSTALL_READY"
    const val DOWNLOAD_ID = "download_id"
    const val INSTALL_TOKEN = "install_token"
    private const val CHANNEL = "app_updates"
    private const val AVAILABLE_ID = 7401
    private const val READY_ID = 7402
    fun allowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    private fun post(context: Context, id: Int, title: String, text: String, intent: Intent): Boolean {
        if (!allowed(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Appoppdateringer", NotificationManager.IMPORTANCE_DEFAULT))
        val pending = PendingIntent.getActivity(context, id,
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return try {
            manager.notify(id, Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title).setContentText(text).setContentIntent(pending).setAutoCancel(true)
                .setOnlyAlertOnce(true).build())
            true
        } catch (_: SecurityException) { false }
    }
    @Synchronized fun available(context: Context, update: AppUpdate?, automatic: Boolean) {
        val prefs = context.getSharedPreferences("update_notifications", Context.MODE_PRIVATE)
        if (!UpdateFlow.eligible(update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT)) {
            context.getSystemService(NotificationManager::class.java).cancel(AVAILABLE_ID); return
        }
        if (!UpdateFlow.shouldNotify(update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT, automatic,
                allowed(context), prefs.getInt("version", 0))) return
        if (post(context, AVAILABLE_ID, "Ny versjon av Nødkontakter", "Versjon ${update!!.versionName} er tilgjengelig. Trykk for å laste ned.",
                Intent(context, MainActivity::class.java).setAction(SHOW_UPDATES))) {
            prefs.edit().putInt("version", update.versionCode).apply()
        }
    }
    @Synchronized fun ready(context: Context, store: UpdateDownloadStore) {
        val record = store.current()?.takeIf { it.stage == DownloadStage.READY && !it.readyNotified } ?: return
        if (UpdateUiVisibility.resumed || UpdateUiVisibility.installing || !UpdateFlow.eligible(record.update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT)) return
        if (post(context, READY_ID, "Oppdateringen er klar til installasjon", "Trykk for å installere Nødkontakter ${record.update.versionName}.",
                Intent(context, MainActivity::class.java).setAction(INSTALL_READY)
                    .putExtra(DOWNLOAD_ID, record.id).putExtra(INSTALL_TOKEN, record.token))) {
            store.change(record.id) { it.copy(readyNotified = true) }
        }
    }
    fun cancelReady(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(READY_ID)
    fun cancelAvailable(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(AVAILABLE_ID)
    fun cancelAll(context: Context) { cancelAvailable(context); cancelReady(context) }
}
