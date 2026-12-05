package no.nodkontakter.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.os.Build
import no.nodkontakter.BuildConfig
import no.nodkontakter.updates.*
import kotlinx.coroutines.Job
import android.provider.Settings
import android.media.RingtoneManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import no.nodkontakter.EmergencyApplication
import no.nodkontakter.audio.RingingService
import no.nodkontakter.data.EmergencySettings
import no.nodkontakter.domain.*
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import no.nodkontakter.telecom.SystemStatus
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EmergencyApplication
    val settings = app.repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EmergencySettings())
    val logs = app.repository.logs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Laster …")
    val now = flow {
        while (true) { emit(ZonedDateTime.now()); delay(30_000) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ZonedDateTime.now())
    val diagnostics = MutableStateFlow("")
    val message = MutableStateFlow("")
    val backgroundExempt = MutableStateFlow(false)
    val audioSettings = app.audioSettings.settings
    val soundImporting = MutableStateFlow(false)
    fun chooseSystemTone(number: String? = null, inherit: Boolean = false) {
        stop()
        viewModelScope.launch {
            runCatching { app.audioSettings.selectTone(number, if (inherit) null else ToneSelection()) }
                .onFailure { message.value = "Ringetonevalget kunne ikke lagres." }
        }
    }
    fun importRingtone(uri: Uri, number: String? = null) {
        if (RingtoneManager.isDefault(uri)) { chooseSystemTone(number); return }
        if (soundImporting.value) return
        stop(); soundImporting.value = true
        viewModelScope.launch {
            try {
                if (number != null && app.repository.settings.first().contacts.none { it.number == number }) {
                    message.value = "Kontakten finnes ikke lenger."; return@launch
                }
                app.audioSettings.importTone(uri, number)
                message.value = "Ringetone lagret på telefonen. Bruk lydtesten for å prøve den."
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { message.value = "Kunne ikke lese lydfilen. Velg en annen ringetone eller en lydfil på maks. 20 MB." }
            finally { soundImporting.value = false }
        }
    }
    fun setVibration(enabled: Boolean) {
        stop()
        viewModelScope.launch { runCatching { app.audioSettings.update { it.copy(vibration = enabled) } }
            .onFailure { message.value = "Vibreringsvalget kunne ikke lagres." } }
    }
    fun setAudioVolume(percent: Int) {
        stop()
        viewModelScope.launch { runCatching { app.audioSettings.update { it.copy(volumePercent = percent.coerceIn(0, 100)) } }
            .onFailure { message.value = "Lydstyrken kunne ikke lagres." } }
    }
    val updateDownload = app.updateDownloads.state
    val autoInstallRequest = MutableStateFlow(0L)
    private val autoInstall = AutoInstallSession()
    val updateUiResumed = MutableStateFlow(false)
    private var monitorJob: Job? = null
    var installFlowActive = false
        set(value) { field = value; UpdateUiVisibility.installing = value }
    fun updateVisibility(resumed: Boolean) {
        UpdateUiVisibility.resumed = resumed
        updateUiResumed.value = resumed
        autoInstall.visibility(resumed)
        monitorJob?.cancel()
        if (resumed) {
            monitorJob = viewModelScope.launch {
                do {
                    runCatching { app.updateCoordinator.reconcile() }
                    delay(1000)
                } while (app.updateDownloads.current()?.stage in setOf(DownloadStage.DOWNLOADING, DownloadStage.VERIFYING))
            }
        } else if (!installFlowActive) {
            viewModelScope.launch(Dispatchers.IO) { runCatching { UpdateNotifications.ready(app, app.updateDownloads) } }
        }
    }
    fun requestInstallFromNotification(id: Long, token: String?) {
        if (UpdateFlow.validInstallTap(app.updateDownloads.current(), id, token)) {
            autoInstall.request(id); autoInstallRequest.value++
        }
    }
    fun consumeAutoInstall() = autoInstall.consume(app.updateDownloads.current())
    fun notifyUpdateReady() {
        app.scope.launch(Dispatchers.IO) { runCatching { UpdateNotifications.ready(app, app.updateDownloads) } }
    }
    suspend fun verifiedUpdate(id: Long) = app.updateCoordinator.verifiedFile(id)
    private val updateRepository = GitHubUpdateRepository(app)
    private var updateJob: Job? = null
    private val cachedUpdate = updateRepository.cached()?.takeIf { it.isNewerThan(BuildConfig.VERSION_CODE) }
    val updates = MutableStateFlow(UpdateUiState(automatic = updateRepository.automatic, update = cachedUpdate,
        message = cachedUpdate?.let { "Versjon ${it.versionName} er tilgjengelig." }
            ?: "Installert versjon ${BuildConfig.VERSION_NAME}. Du kan sjekke etter oppdateringer nedenfor."))
    fun checkUpdates(manual: Boolean = false) {
        if (updateJob?.isActive == true || (!manual && !updateRepository.shouldCheck(System.currentTimeMillis()))) return
        updates.value = updates.value.copy(checking = true, message = "Sjekker GitHub …")
        updateJob = viewModelScope.launch {
            try {
                val latest = updateRepository.fetch()
                UpdateNotifications.available(app, latest, updateRepository.automatic)
                val newer = latest?.takeIf { it.isNewerThan(BuildConfig.VERSION_CODE) }
                updates.value = updates.value.copy(checking = false, update = newer,
                    message = when {
                        latest == null -> "Ingen publisert oppdatering funnet ennå."
                        newer == null -> "Du har nyeste versjon (${BuildConfig.VERSION_NAME})."
                        newer.minSdk > Build.VERSION.SDK_INT -> "Ny versjon krever Android API ${newer.minSdk} eller nyere."
                        else -> "Versjon ${newer.versionName} er tilgjengelig."
                    })
            } catch (cancelled: CancellationException) {
                updates.value = updates.value.copy(checking = false)
                throw cancelled
            } catch (_: Exception) {
                updates.value = updates.value.copy(checking = false,
                    message = "Kunne ikke sjekke GitHub. Kontroller internett og prøv igjen. Anropsfunksjonen fungerer uavhengig av dette.")
            }
        }
    }
    fun automaticUpdates(enabled: Boolean) {
        updateRepository.automatic = enabled
        updates.value = updates.value.copy(automatic = enabled)
        viewModelScope.launch(Dispatchers.Default) { runCatching { UpdateScheduler.sync(app) } }
        if (enabled) checkUpdates()
    }
    fun downloadUpdate() {
        val update = updates.value.update ?: return
        if (updates.value.downloading || !update.isNewerThan(BuildConfig.VERSION_CODE) || update.minSdk > Build.VERSION.SDK_INT) return
        updates.value = updates.value.copy(downloading = true)
        viewModelScope.launch {
            try {
                val id = updateRepository.download(update)
                if (updateUiResumed.value) { autoInstall.request(id); autoInstallRequest.value++ }
                updateVisibility(updateUiResumed.value)
                updates.value = updates.value.copy(downloading = false,
                    message = "Nedlasting startet. Pakkeinstallasjonen åpnes når filen er kontrollert. Android ber deg bekrefte installasjonen.")
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { updates.value = updates.value.copy(downloading = false, message = "Nedlastingen kunne ikke startes. Prøv igjen eller åpne GitHub.") }
        }
    }
    fun refresh() {
        UpdateNotifications.available(app, updateRepository.cached(), updateRepository.automatic)
        checkUpdates()
        val status = SystemStatus(app)
        diagnostics.value = status.diagnostics()
        backgroundExempt.value = status.backgroundStartExempt()
        viewModelScope.launch { runCatching { app.repository.pruneRepeat(SystemClock.elapsedRealtime(),
            Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)) } }
    }
    fun backgroundSettingsUnavailable() { message.value = "Systemdialogen kunne ikke åpnes. Åpne batteriinnstillinger og tillat bakgrunnsaktivitet for Nødkontakter." }
    fun save(number: String, region: String, name: String = "") {
        val country = region.trim().uppercase()
        if (country !in Locale.getISOCountries()) { message.value = "Bruk landskode med to bokstaver, for eksempel NO."; return }
        val normalized = PhoneNumberNormalizer().normalize(number, country)
        if (normalized == null) { message.value = "Skriv et gyldig telefonnummer. Ta med + og landskode ved behov."; return }
        stop()
        viewModelScope.launch {
            runCatching { app.repository.addContact(normalized, name, country) }
                .onSuccess { message.value = "Nødkontakt lagret: $normalized." }
                .onFailure { message.value = "Nummeret kunne ikke lagres." }
        }
    }
    fun contactSelectionFailed() { message.value = "Kunne ikke hente et telefonnummer. Prøv igjen eller legg til manuelt." }
    fun addFromContact(uri: Uri, region: String) {
        viewModelScope.launch {
            try {
                val contact = withContext(Dispatchers.IO) {
                    app.contentResolver.query(uri, arrayOf(Phone.NUMBER, Phone.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (!cursor.moveToFirst()) null else {
                            val number = cursor.getString(cursor.getColumnIndexOrThrow(Phone.NUMBER))
                            val name = cursor.getString(cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)) ?: ""
                            number?.let { it to name }
                        }
                    }
                }
                if (contact == null) contactSelectionFailed() else save(contact.first, region, contact.second)
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { contactSelectionFailed() }
        }
    }
    fun removeContact(number: String) {
        stop()
        viewModelScope.launch {
            runCatching {
                app.repository.removeContact(number)
                app.audioSettings.update { it.copy(contactTones = it.contactTones - number) }
            }
                .onFailure { message.value = "Kontakten kunne ikke fjernes." }
        }
    }
    fun toggle(enabled: Boolean) {
        val status = SystemStatus(app)
        if (enabled && settings.value.configurationError) {
            message.value = "De nye reglene kunne ikke leses. Tilbakestill reglene i Innstillinger før du aktiverer."; return
        }
        if (enabled && (settings.value.contacts.isEmpty() || !status.screeningRole() || status.singleSubscription() == null)) {
            message.value = "Lagre et nummer, gi telefonstatus og velg anropsfiltrering. Prototypen krever én aktiv SIM."; return
        }
        if (!enabled) stop()
        viewModelScope.launch { runCatching { app.repository.setEnabled(enabled) }.onFailure { message.value = "Innstillingen kunne ikke lagres." } }
    }
    private fun changeRules(transform: (RuleConfiguration) -> RuleConfiguration) {
        stop()
        viewModelScope.launch {
            runCatching { app.repository.updateRules(transform) }
                .onFailure { message.value = "Endringen kunne ikke lagres. Kontroller reglene og prøv igjen." }
        }
    }
    fun updateGlobal(transform: (GlobalRules) -> GlobalRules) = changeRules { it.copy(global = transform(it.global)) }
    fun updateContact(number: String, rule: ContactRules) = changeRules {
        it.copy(contacts = if (rule == ContactRules()) it.contacts - number else it.contacts + (number to rule))
    }
    fun pauseContact(number: String, enabled: Boolean) = changeRules {
        val rule = (it.contacts[number] ?: ContactRules()).copy(enabled = enabled)
        it.copy(contacts = if (rule == ContactRules()) it.contacts - number else it.contacts + (number to rule))
    }
    fun savePeriod(period: QuietPeriod) = changeRules {
        it.copy(periods = (it.periods.filterNot { p -> p.id == period.id } + period).sortedBy { p -> p.id })
    }
    fun deletePeriod(id: String) = changeRules {
        it.copy(periods = it.periods.filterNot { p -> p.id == id }, contacts = it.contacts.mapValues { (_, rule) ->
            rule.copy(quietIds = rule.quietIds - id)
        })
    }
    fun renameContact(oldNumber: String, raw: String, name: String, region: String, rule: ContactRules) {
        val number = PhoneNumberNormalizer().normalize(raw, region)
        if (number == null) { message.value = "Skriv et gyldig telefonnummer."; return }
        stop()
        viewModelScope.launch {
            runCatching {
                app.repository.editContact(oldNumber, number, name.trim(), rule)
                app.audioSettings.update { it.renameContact(oldNumber, number) }
            }
                .onFailure { message.value = "Kontakten kunne ikke endres. Nummeret kan allerede være registrert." }
        }
    }
    fun resetRules() {
        stop()
        viewModelScope.launch {
            runCatching { app.repository.resetRules() }
                .onSuccess { message.value = "Nye regler er nullstilt. Nødkontakter, lyd og batteriunntak er beholdt." }
                .onFailure { message.value = "Reglene kunne ikke nullstilles." }
        }
    }
    fun test() = testContactSound(null)
    fun testContactSound(number: String?) {
        stop()
        runCatching { app.startForegroundService(Intent(app, RingingService::class.java).putExtra(RingingService.TEST, true)
            .putExtra(RingingService.SOUND_CONTACT, number)) }
            .onFailure { message.value = "Android avviste lydtesten. Se diagnostikk." }
    }
    // Explicit service Intents are matched by component, not object identity.
    @SuppressLint("ImplicitSamInstance")
    fun stop() { app.newCall(); app.stopService(Intent(app, RingingService::class.java)) }
    fun clearLog() { viewModelScope.launch { runCatching { app.repository.clearLog() } } }
}
