package no.nodkontakter.telecom

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.telephony.SubscriptionManager

class SystemStatus(private val context: Context) {
    fun has(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    fun screeningRole(): Boolean = context.getSystemService(RoleManager::class.java).let {
        it.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && it.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }
    fun singleSubscription(): Int? {
        if (!has(Manifest.permission.READ_PHONE_STATE)) return null
        return try {
            context.getSystemService(SubscriptionManager::class.java).activeSubscriptionInfoList
                ?.singleOrNull()?.subscriptionId
        } catch (_: SecurityException) { null }
          catch (_: UnsupportedOperationException) { null }
    }
    fun ordinaryRingtoneAudible(): Boolean {
        val audio = context.getSystemService(AudioManager::class.java)
        val filter = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
        return audio.ringerMode == AudioManager.RINGER_MODE_NORMAL && audio.getStreamVolume(AudioManager.STREAM_RING) > 0 &&
            filter == NotificationManager.INTERRUPTION_FILTER_ALL
    }
    fun backgroundStartExempt(): Boolean = context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)
    fun diagnostics(): String {
        val audio = context.getSystemService(AudioManager::class.java)
        val nm = context.getSystemService(NotificationManager::class.java)
        val dnd = when(nm.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL -> "Av"
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Kun alarmer"
            NotificationManager.INTERRUPTION_FILTER_NONE -> "Alle avbrudd blokkert – alarmlyd kan være sperret"
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Prioritert – kontroller at alarmer er tillatt"
            else -> "Ukjent – kontroller systeminnstillingene"
        }
        return listOf(
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER}",
            "Anropsfiltrering: ${if (screeningRole()) "Valgt" else "Ikke valgt"}",
            "Telefonstatus: ${if(has(Manifest.permission.READ_PHONE_STATE)) "Tillatt" else "Mangler"}",
            "Lagrede kontakter: ${if(has(Manifest.permission.READ_CONTACTS)) "Tillatt" else "Mangler – slike anrop kan utebli"}",
            "Varslinger: ${if(nm.areNotificationsEnabled()) "Tillatt" else "Av"}",
            "SIM: ${if(singleSubscription() != null) "Én aktiv – støttet i prototypen" else "Ingen eller flere aktive – anropslyd deaktivert"}",
            "Alarmvolum: ${audio.getStreamVolume(AudioManager.STREAM_ALARM)}/${audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)}",
            "Ikke forstyrr: $dnd",
            "Oppstart ved anrop: ${if(backgroundStartExempt()) "Batteriunntak gitt" else "Batteriunntak mangler – Android kan avvise lyd og vibrering"}",
            "Lydtest må bekreftes med ørene. Avspilling betyr ikke at lyden er hørbar.",
            if(Build.VERSION.SDK_INT >= 37) "Android 17: Eksperimentell; nye bakgrunnslydregler må testes fysisk." else "Test ringetone og vibrering med et ekte anrop etter endringer."
        ).joinToString("\n\n")
    }
}
