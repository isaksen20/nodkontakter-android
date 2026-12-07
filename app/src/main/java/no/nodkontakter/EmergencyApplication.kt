package no.nodkontakter

import android.app.Application
import kotlinx.coroutines.*
import no.nodkontakter.data.EmergencyRepository
import no.nodkontakter.data.AudioSettingsRepository
import no.nodkontakter.domain.CallEventRegistry

class EmergencyApplication : Application() {
    val notificationAlarmAudio by lazy { no.nodkontakter.notificationalarms.NotificationAlarmAudioRepository(this) }
    val notificationAlarms by lazy { no.nodkontakter.notificationalarms.NotificationAlarmStore(this) }
    val updateDownloads by lazy { no.nodkontakter.updates.UpdateDownloadStore(this) }
    val updateCoordinator by lazy { no.nodkontakter.updates.UpdateDownloadCoordinator(this, updateDownloads) }
    override fun onCreate() {
        super.onCreate()
        no.nodkontakter.language.AppStrings.initialize(this)
        scope.launch(Dispatchers.Default) {
            runCatching { no.nodkontakter.updates.UpdateScheduler.sync(this@EmergencyApplication) }
        }
    }
    val callEvents = CallEventRegistry()
    val audioSettings by lazy { AudioSettingsRepository(this) }
    val repository by lazy { EmergencyRepository(this) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var callGeneration = 0L
        private set
    fun newCall(): Long = ++callGeneration
    fun log(message: String) { scope.launch { runCatching { repository.log(message) } } }
}
