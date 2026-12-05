package no.nodkontakter

import android.app.Application
import kotlinx.coroutines.*
import no.nodkontakter.data.EmergencyRepository
import no.nodkontakter.data.AudioSettingsRepository
import no.nodkontakter.domain.CallEventRegistry

class EmergencyApplication : Application() {
    val callEvents = CallEventRegistry()
    val audioSettings by lazy { AudioSettingsRepository(this) }
    val repository by lazy { EmergencyRepository(this) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var callGeneration = 0L
        private set
    fun newCall(): Long = ++callGeneration
    fun log(message: String) { scope.launch { runCatching { repository.log(message) } } }
}
