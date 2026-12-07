package no.nodkontakter.ui

import android.Manifest
import android.media.RingtoneManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import no.nodkontakter.R
import no.nodkontakter.language.text
import no.nodkontakter.notificationalarms.*

@Composable
internal fun NotificationAlarmsScreen(vm: NotificationAlarmViewModel = viewModel()) {
    val context = LocalContext.current
    val audio by vm.audio.collectAsStateWithLifecycle()
    val importingAudio by vm.importingAudio.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val access by vm.access.collectAsStateWithLifecycle()
    val connected by vm.connected.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<NotificationAlarmRule?>(null) }
    var editor by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var reset by remember { mutableStateOf(false) }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = if (Build.VERSION.SDK_INT >= 33) result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
                else result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri == null || RingtoneManager.isDefault(uri)) vm.usePhoneAudio() else vm.importAudio(uri)
        }
    }
    val audioFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importAudio(uri) }
    val systemSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    fun settings(intent: Intent) { runCatching { systemSettings.launch(intent) }.onFailure { vm.message.value = R.string.alarm_permission_failed } }
    Text(text(R.string.alarm_help))
    if (state.configurationError) {
        Text(text(R.string.alarm_corrupt), color = MaterialTheme.colorScheme.error)
        Button(onClick = { reset = true }) { Text(text(R.string.alarm_reset)) }
    } else {
        ToggleRow(text(R.string.alarm_enable), state.enabled, vm::enabled)
        Text(text(if (access.ready && connected) R.string.alarm_ready else R.string.alarm_not_ready),
            color = if (access.ready && connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        if (state.active.isNotEmpty()) ActiveNotificationAlarmCard(state, playback, vm::stop, vm::replay)
        message?.let { Text(text(it), color = MaterialTheme.colorScheme.primary) }
        HorizontalDivider()
        NotificationAlarmAudioControls(audio, importingAudio, state.active.isNotEmpty(), {
            runCatching { audioPicker.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))) }
                .onFailure { vm.message.value = R.string.message_024 }
        }, { runCatching { audioFile.launch(arrayOf("audio/*")) }.onFailure { vm.message.value = R.string.alarm_audio_import_failed } },
            vm::usePhoneAudio, vm::audioVolume, vm::testAudio)
        HorizontalDivider()
        Text(text(R.string.alarm_access), style = MaterialTheme.typography.titleMedium)
        Text(text(R.string.alarm_access_help), style = MaterialTheme.typography.bodySmall)
        if (!access.listener) Button(onClick = {
            runCatching { systemSettings.launch(NotificationAlarmAccess.listenerSettings(context)) }
                .onFailure { settings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }) { Text(text(R.string.alarm_grant)) }
        else {
            Text(text(if (connected) R.string.alarm_connected else R.string.alarm_waiting))
            if (!connected) OutlinedButton(onClick = {
                NotificationListenerService.requestRebind(ComponentName(context, AlarmNotificationListener::class.java)); vm.refresh()
            }) { Text(text(R.string.alarm_reconnect)) }
        }
        if (!access.listener && Build.VERSION.SDK_INT >= 33) {
            Text(text(R.string.alarm_restricted), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { settings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) {
                Text(text(R.string.alarm_app_settings))
            }
        }
        if (!access.notifications) OutlinedButton(onClick = {
            if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else settings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }) { Text(text(R.string.message_079)) }
        if (!access.battery) OutlinedButton(onClick = {
            settings(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
        }) { Text(text(R.string.alarm_background)) }
        if (!access.fullScreen && Build.VERSION.SDK_INT >= 34) {
            OutlinedButton(onClick = { settings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))) }) {
                Text(text(R.string.alarm_fullscreen))
            }
            Text(text(R.string.alarm_fullscreen_help), style = MaterialTheme.typography.bodySmall)
        }
        Text(text(R.string.alarm_sound_help), style = MaterialTheme.typography.bodySmall)
        if (access.volume == 0) {
            Text(text(R.string.alarm_volume_zero), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { settings(Intent(Settings.ACTION_SOUND_SETTINGS)) }) { Text(text(R.string.message_072)) }
        }
        HorizontalDivider()
        if (state.rules.isEmpty()) Text(text(R.string.alarm_no_rules))
        state.rules.forEach { rule -> key(rule.id) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow(rule.appLabel, rule.enabled, { vm.save(rule.copy(enabled = it)) }, rule.alarmText)
                    Text(rule.packageName, style = MaterialTheme.typography.bodySmall)
                    Text(text(R.string.alarm_code) + ": " + rule.code)
                    if (apps.isNotEmpty() && apps.none { it.packageName == rule.packageName }) Text(text(R.string.alarm_missing_app), color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { editing = rule; editor = true }) { Text(text(R.string.message_067)) }
                        TextButton(onClick = { deleting = rule.id }) { Text(text(R.string.message_068)) }
                    }
                    OutlinedButton(onClick = { vm.test(rule) }) { Text(text(R.string.alarm_test)) }
                }
            }
        } }
        Button(onClick = { editing = null; editor = true }, enabled = state.rules.size < MAX_ALARM_RULES) { Text(text(R.string.alarm_add)) }
        if (state.rules.size >= MAX_ALARM_RULES) Text(text(R.string.alarm_rules_limit))
        Text(text(R.string.alarm_test_note), style = MaterialTheme.typography.bodySmall)
        Text(text(R.string.alarm_delivery_help), style = MaterialTheme.typography.bodySmall)
    }
    if (editor) NotificationAlarmRuleEditor(editing, apps, { editor = false }, { vm.save(it); editor = false })
    deleting?.let { id -> AlertDialog(onDismissRequest = { deleting = null }, text = { Text(text(R.string.alarm_delete)) },
        confirmButton = { TextButton(onClick = { vm.delete(id); deleting = null }) { Text(text(R.string.message_068)) } },
        dismissButton = { TextButton(onClick = { deleting = null }) { Text(text(R.string.message_102)) } }) }
    if (reset) AlertDialog(onDismissRequest = { reset = false }, text = { Text(text(R.string.alarm_reset_confirm)) },
        confirmButton = { TextButton(onClick = { vm.reset(); reset = false }) { Text(text(R.string.message_101)) } },
        dismissButton = { TextButton(onClick = { reset = false }) { Text(text(R.string.message_102)) } })
}

@Composable
internal fun ActiveNotificationAlarmCard(state: NotificationAlarmState, playback: AlarmPlaybackStatus,
                                         onStop: () -> Unit, onReplay: () -> Unit) {
    val context = LocalContext.current
    val fallback by (context.applicationContext as no.nodkontakter.EmergencyApplication).notificationAlarms.audioFallback.collectAsStateWithLifecycle()
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text(R.string.alarm_active), style = MaterialTheme.typography.titleLarge)
            Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text(text(R.string.alarm_stop)) }
            state.active.forEach { alarm ->
                if (alarm.test) Text(text(R.string.alarm_test_badge))
                Text(alarm.alarmText, style = MaterialTheme.typography.headlineSmall)
                Text(alarm.appLabel)
            }
            val status = when (playback) {
                AlarmPlaybackStatus.STARTING -> R.string.alarm_starting
                AlarmPlaybackStatus.PLAYING -> R.string.alarm_playing
                AlarmPlaybackStatus.FAILED -> R.string.alarm_failed
                AlarmPlaybackStatus.TIMED_OUT -> R.string.alarm_timeout
                AlarmPlaybackStatus.IDLE -> R.string.alarm_restart_hint
            }
            Text(text(status))
            if (fallback && playback == AlarmPlaybackStatus.PLAYING) Text(text(R.string.alarm_audio_fallback))
            if (playback !in setOf(AlarmPlaybackStatus.PLAYING, AlarmPlaybackStatus.STARTING))
                OutlinedButton(onClick = onReplay) { Text(text(R.string.alarm_replay)) }
        }
    }
}

@Composable
private fun NotificationAlarmRuleEditor(rule: NotificationAlarmRule?, apps: List<NotificationSourceApp>,
                                        onDismiss: () -> Unit, onSave: (NotificationAlarmRule) -> Unit) {
    var selected by remember { mutableStateOf(rule?.let { NotificationSourceApp(it.packageName, it.appLabel) }) }
    var code by remember { mutableStateOf(rule?.code ?: "") }
    var alarmText by remember { mutableStateOf(rule?.alarmText ?: "") }
    var appPicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(text(if (rule == null) R.string.alarm_add else R.string.alarm_edit)) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text(R.string.alarm_app))
                OutlinedButton(onClick = { appPicker = true }) { Text(selected?.label ?: text(R.string.alarm_choose_app)) }
                selected?.let { Text(it.packageName, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(code, { if (it.length <= 200) code = it }, label = { Text(text(R.string.alarm_code)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false))
                Text(text(R.string.alarm_code_help), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(alarmText, { if (it.length <= 500) alarmText = it }, label = { Text(text(R.string.alarm_message)) }, minLines = 2, maxLines = 5)
                if (error) Text(text(R.string.alarm_save_failed), color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = { TextButton(onClick = {
            val app = selected
            if (app == null || code.isBlank() || alarmText.isBlank()) error = true
            else onSave(NotificationAlarmRule(id = rule?.id ?: java.util.UUID.randomUUID().toString(), packageName = app.packageName,
                appLabel = app.label, code = code.trim(), alarmText = alarmText.trim(), enabled = rule?.enabled ?: true))
        }) { Text(text(R.string.message_173)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(text(R.string.message_102)) } })
    if (appPicker) {
        var query by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { appPicker = false }, title = { Text(text(R.string.alarm_choose_app)) }, text = {
            Column {
                OutlinedTextField(query, { query = it }, label = { Text(text(R.string.alarm_search)) }, singleLine = true)
                Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                    if (apps.isEmpty()) Text(text(R.string.alarm_no_apps))
                    apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }.forEach { app ->
                        TextButton(onClick = { selected = app; appPicker = false }, modifier = Modifier.fillMaxWidth()) {
                            Column { Text(app.label); Text(app.packageName, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { appPicker = false }) { Text(text(R.string.message_019)) } })
    }
}
