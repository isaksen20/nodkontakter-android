package no.nodkontakter.notificationalarms

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

object NotificationAlarmAccess {
    fun listener(context: Context) = context.getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(context, AlarmNotificationListener::class.java))
    fun notifications(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && (manager.getNotificationChannel(NotificationAlarmNotifications.CHANNEL)?.importance ?: 1) > 0
    }
    fun battery(context: Context) = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    fun fullScreen(context: Context) = Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    fun alarmVolume(context: Context) = context.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM)
    fun canArm(context: Context) = (context.applicationContext as no.nodkontakter.EmergencyApplication).notificationAlarmAudio.snapshot().volumePercent > 0 && alarmVolume(context) > 0 && listener(context) && notifications(context) && (Build.VERSION.SDK_INT < 31 || battery(context))
    fun listenerSettings(context: Context) = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(context, AlarmNotificationListener::class.java).flattenToString())
}
data class NotificationSourceApp(val packageName: String, val label: String)
object NotificationSourceApps {
    @Suppress("DEPRECATION")
    fun installed(context: Context): List<NotificationSourceApp> = context.packageManager.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).mapNotNull { info ->
        val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
        if (packageName == context.packageName) null else NotificationSourceApp(packageName,
            info.loadLabel(context.packageManager).toString().take(160).ifBlank { packageName.take(160) })
    }.distinctBy { it.packageName }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
}
