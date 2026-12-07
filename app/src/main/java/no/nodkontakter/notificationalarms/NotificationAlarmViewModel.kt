package no.nodkontakter.notificationalarms

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import no.nodkontakter.EmergencyApplication
import no.nodkontakter.R
import android.net.Uri
import android.media.RingtoneManager
import kotlinx.coroutines.CancellationException
import no.nodkontakter.language.*

data class AlarmAccessState(val listener: Boolean = false, val notifications: Boolean = false,
    val battery: Boolean = false, val fullScreen: Boolean = false, val volume: Int = 0, val ready: Boolean = false)
class NotificationAlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EmergencyApplication
    private val store = app.notificationAlarms
    val state = store.state
    val connected = store.connected
    val playback = store.playback
    val access = MutableStateFlow(AlarmAccessState())
    val audio = app.notificationAlarmAudio.state
    val importingAudio = MutableStateFlow(false)
    fun usePhoneAudio() { viewModelScope.launch {
        runCatching { app.notificationAlarmAudio.usePhone() }.onFailure { message.value = R.string.alarm_audio_save_failed }
        refresh()
    } }
    fun audioVolume(percent: Int) { viewModelScope.launch {
        runCatching { app.notificationAlarmAudio.volume(percent) }.onFailure { message.value = R.string.alarm_audio_save_failed }
        refresh()
    } }
    fun importAudio(uri: Uri) {
        if (RingtoneManager.isDefault(uri)) { usePhoneAudio(); return }
        if (importingAudio.value) return
        importingAudio.value = true
        viewModelScope.launch {
            try { app.notificationAlarmAudio.importSound(uri) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message.value = R.string.alarm_audio_import_failed }
            finally { importingAudio.value = false }
        }
    }
    fun testAudio() = test(NotificationAlarmRule(packageName = app.packageName,
        appLabel = LanguagePolicy.appName(AppLanguage.systemTag()), code = "AUDIO_TEST", alarmText = text(R.string.alarm_test)))
    val apps = MutableStateFlow<List<NotificationSourceApp>>(emptyList())
    val message = MutableStateFlow<Int?>(null)
    init { refresh() }
    fun refresh() {
        NotificationAlarmNotifications.createChannel(app)
        access.value = AlarmAccessState(NotificationAlarmAccess.listener(app), NotificationAlarmAccess.notifications(app),
            NotificationAlarmAccess.battery(app), NotificationAlarmAccess.fullScreen(app), NotificationAlarmAccess.alarmVolume(app), NotificationAlarmAccess.canArm(app))
        viewModelScope.launch(Dispatchers.IO) { apps.value = runCatching { NotificationSourceApps.installed(app) }.getOrDefault(emptyList()) }
    }
    fun enabled(value: Boolean) {
        if (value && (!NotificationAlarmAccess.canArm(app) || store.current().rules.none { it.enabled })) {
            message.value = R.string.alarm_setup_required; return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                store.enabled(value)
                if (!value) store.current().session?.let { NotificationAlarmCommands.stop(app, it) }
            }.onFailure { message.value = R.string.alarm_save_failed }
        }
    }
    fun save(rule: NotificationAlarmRule) { viewModelScope.launch(Dispatchers.IO) {
        runCatching { store.saveRule(rule) }.onSuccess { message.value = R.string.alarm_saved }.onFailure { message.value = R.string.alarm_save_failed }
    } }
    fun delete(id: String) { viewModelScope.launch(Dispatchers.IO) {
        runCatching { store.deleteRule(id) }.onFailure { message.value = R.string.alarm_save_failed }
    } }
    fun test(rule: NotificationAlarmRule) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { store.test(rule) }.onSuccess { NotificationAlarmCommands.start(app, it) }
                .onFailure { message.value = R.string.alarm_stop_before_test }
        }
    }
    fun stop() { store.current().session?.let { NotificationAlarmCommands.stop(app, it) } }
    fun replay() { store.current().session?.let { NotificationAlarmCommands.start(app, it, restart = true) } }
    fun reset() {
        stop()
        viewModelScope.launch(Dispatchers.IO) { runCatching { store.reset(); app.notificationAlarmAudio.reset() }.onFailure { message.value = R.string.alarm_save_failed } }
    }
}
