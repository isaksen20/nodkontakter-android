package no.nodkontakter.ui

import no.nodkontakter.R
import no.nodkontakter.language.*

import android.Manifest
import android.content.ClipData
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import kotlinx.coroutines.launch
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onGloballyPositioned
import no.nodkontakter.updates.*
import android.media.RingtoneManager
import no.nodkontakter.BuildConfig
import no.nodkontakter.updates.UpdateSource
import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import no.nodkontakter.domain.*

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }
    private val mainVm by lazy { ViewModelProvider(this)[MainViewModel::class.java] }
    private data class UpdateRoute(val sequence: Long, val id: Long = -1, val token: String? = null)
    private var route by mutableStateOf<UpdateRoute?>(null)
    private var routeSequence = 0L
    private var permissionDownloadId = -1L
    private val installer = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        mainVm.installFlowActive = false
    }
    private val installPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val id = permissionDownloadId
        permissionDownloadId = -1L
        mainVm.installFlowActive = false
        if (id > 0 && packageManager.canRequestPackageInstalls()) lifecycleScope.launch { lifecycle.withResumed { openInstaller(id) } }
        else mainVm.message.value = text(R.string.message_020)
    }
    private fun readUpdateIntent(incoming: Intent?) {
        if (incoming?.action == UpdateNotifications.SHOW_UPDATES || incoming?.action == UpdateNotifications.INSTALL_READY) {
            route = UpdateRoute(++routeSequence,
                if (incoming.action == UpdateNotifications.INSTALL_READY) incoming.getLongExtra(UpdateNotifications.DOWNLOAD_ID, -1) else -1,
                incoming.getStringExtra(UpdateNotifications.INSTALL_TOKEN))
            setIntent(Intent(this, MainActivity::class.java))
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); readUpdateIntent(intent) }
    override fun onResume() { super.onResume(); mainVm.updateVisibility(true) }
    override fun onPause() { mainVm.updateVisibility(false); super.onPause() }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("install_permission_download", permissionDownloadId)
        super.onSaveInstanceState(outState)
    }
    private fun openInstaller(id: Long) {
        if (mainVm.installFlowActive) return
        mainVm.installFlowActive = true
        lifecycleScope.launch {
            try {
                val file = mainVm.verifiedUpdate(id)
                if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    mainVm.installFlowActive = false; mainVm.notifyUpdateReady(); return@launch
                }
                if (!packageManager.canRequestPackageInstalls()) {
                    permissionDownloadId = id
                    installPermission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${packageName}")))
                } else {
                    val uri = FileProvider.getUriForFile(this@MainActivity, "${packageName}.updates", file)
                    UpdateNotifications.cancelReady(this@MainActivity)
                    installer.launch(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        .apply { clipData = ClipData.newRawUri(text(R.string.message_021), uri) }
                        .putExtra(Intent.EXTRA_RETURN_RESULT, true))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { mainVm.installFlowActive = false; throw cancelled }
              catch (_: Exception) {
                permissionDownloadId = -1L; mainVm.installFlowActive = false
                mainVm.message.value = text(R.string.message_022)
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionDownloadId = savedInstanceState?.getLong("install_permission_download", -1) ?: -1
        if (permissionDownloadId > 0) mainVm.installFlowActive = true
        readUpdateIntent(intent)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF8AD4C0))
                else lightColorScheme(primary = Color(0xFF126653), primaryContainer = Color(0xFFC5EFDF))) {
                var firstRun by rememberSaveable { mutableStateOf(AppLanguage.firstRun(this@MainActivity)) }
                if (firstRun) LanguagePicker(firstRun = true, onDismiss = {}, onSave = { tag ->
                    if (AppLanguage.save(this@MainActivity, tag)) { firstRun = false; recreate(); true } else false
                }) else AppScreen()
            }
        }
    }

    @Composable
    private fun AppScreen(vm: MainViewModel = viewModel()) {
        val settings by vm.settings.collectAsStateWithLifecycle()
        val now by vm.now.collectAsStateWithLifecycle()
        val diagnostics by vm.diagnostics.collectAsStateWithLifecycle()
        val logs by vm.logs.collectAsStateWithLifecycle()
        val message by vm.message.collectAsStateWithLifecycle()
        val backgroundExempt by vm.backgroundExempt.collectAsStateWithLifecycle()
        val updates by vm.updates.collectAsStateWithLifecycle()
        val pendingUpdate by vm.updateDownload.collectAsStateWithLifecycle()
        val updateResumed by vm.updateUiResumed.collectAsStateWithLifecycle()
        val installRequest by vm.autoInstallRequest.collectAsStateWithLifecycle()
        val updateAnchor = remember { BringIntoViewRequester() }
        var updateAnchorPlaced by remember { mutableStateOf(false) }
        var scrollToUpdate by rememberSaveable { mutableStateOf(false) }
        val audio by vm.audioSettings.collectAsStateWithLifecycle()
        val importingTone by vm.soundImporting.collectAsStateWithLifecycle()
        var page by rememberSaveable { mutableIntStateOf(0) }
        var languageDialog by rememberSaveable { mutableStateOf(false) }
        if (languageDialog) LanguagePicker(firstRun = false, onDismiss = { languageDialog = false }, onSave = { tag ->
            if (AppLanguage.save(this@MainActivity, tag)) {
                languageDialog = false; vm.message.value = ""; recreate(); true
            } else false
        })
        LaunchedEffect(route) {
            route?.let {
                page = 2; scrollToUpdate = true
                vm.requestInstallFromNotification(it.id, it.token)
                route = null
            }
        }
        LaunchedEffect(page, scrollToUpdate, updateAnchorPlaced) {
            if (page == 2 && scrollToUpdate && updateAnchorPlaced) {
                updateAnchor.bringIntoView(); scrollToUpdate = false
            }
        }
        LaunchedEffect(pendingUpdate, updateResumed, installRequest) {
            if (updateResumed && vm.consumeAutoInstall()) pendingUpdate?.let { openInstaller(it.id) }
        }
        var number by rememberSaveable { mutableStateOf("") }
        var region by rememberSaveable { mutableStateOf("NO") }
        var editingContact by remember { mutableStateOf<EmergencyContact?>(null) }
        var editingPeriod by remember { mutableStateOf<QuietPeriod?>(null) }
        var periodDialog by rememberSaveable { mutableStateOf(false) }
        var deleteContact by remember { mutableStateOf<EmergencyContact?>(null) }
        var deletePeriod by remember { mutableStateOf<QuietPeriod?>(null) }
        var resetDialog by rememberSaveable { mutableStateOf(false) }
        var soundContact by remember { mutableStateOf<EmergencyContact?>(null) }
        var toneTarget by rememberSaveable { mutableStateOf<String?>(null) }
        val tonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                @Suppress("DEPRECATION")
                val uri = if (Build.VERSION.SDK_INT >= 33) result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
                    else result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                if (uri == null || RingtoneManager.isDefault(uri)) vm.chooseSystemTone(toneTarget)
                else vm.importRingtone(uri, toneTarget)
            }
        }
        val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) vm.importRingtone(uri, toneTarget)
        }
        fun pickTone(number: String?, file: Boolean = false) {
            toneTarget = number
            runCatching {
                if (file) audioFilePicker.launch(arrayOf("audio/*"))
                else tonePicker.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)))
            }.onFailure { vm.message.value = text(R.string.message_024) }
        }
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.refresh() }
        val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
        val backgroundSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
        val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) result.data?.data?.let { vm.addFromContact(it, region) } ?: vm.contactSelectionFailed()
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) { if (message.isNotBlank()) snackbar.showSnackbar(legacy(message)) }
        fun requestBackground() {
            runCatching { backgroundSettings.launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${packageName}"))) }
                .onFailure { runCatching { backgroundSettings.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    .onFailure { vm.backgroundSettingsUnavailable() } }
        }
        val scrollState = remember(page) { ScrollState(0) }
        LaunchedEffect(page) { if (page != 2) updateAnchorPlaced = false }
        BackHandler(enabled = page != 0) { page = 0 }
        val titles = listOf(text(R.string.message_025), LanguagePolicy.appName(AppLanguage.systemTag()), text(R.string.message_026), text(R.string.message_027), text(R.string.alarm_nav))
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }, bottomBar = {
            NavigationBar {
                titles.forEachIndexed { index, title ->
                    NavigationBarItem(selected = page == index, onClick = { page = index },
                        icon = { Text(listOf("⌂", "♡", "⚙", "ⓘ", "!")[index]) }, label = { Text(title) })
                }
            }
        }) { padding ->
            Column(Modifier.padding(padding).consumeWindowInsets(padding).verticalScroll(scrollState)
                .padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (page == 0) LanguagePolicy.appName(AppLanguage.systemTag()) else titles[page], style = MaterialTheme.typography.headlineLarge)
                if (page == 0) {
                    val alarmStore = (application as no.nodkontakter.EmergencyApplication).notificationAlarms
                    val activeAlarms by alarmStore.state.collectAsStateWithLifecycle()
                    val alarmPlayback by alarmStore.playback.collectAsStateWithLifecycle()
                    if (activeAlarms.active.isNotEmpty()) ActiveNotificationAlarmCard(activeAlarms, alarmPlayback,
                        { activeAlarms.session?.let { no.nodkontakter.notificationalarms.NotificationAlarmCommands.stop(this@MainActivity, it) } },
                        { activeAlarms.session?.let { no.nodkontakter.notificationalarms.NotificationAlarmCommands.start(this@MainActivity, it, restart = true) } })
                    Text(text(R.string.message_028), style = MaterialTheme.typography.bodyLarge)
                    if (updates.update != null) UpdateCard(updates, { vm.checkUpdates(true) }, vm::downloadUpdate,
                        { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateSource.HOME))) } },
                        pending = pendingUpdate, onInstall = { pendingUpdate?.let { openInstaller(it.id) } })
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ToggleRow(text(R.string.message_059), settings.enabled, vm::toggle,
                                if (settings.enabled) text(R.string.message_029) else text(R.string.message_030))
                            val active = settings.contacts.count { settings.rules.contacts[it.number]?.enabled != false }
                            Text(text(R.string.message_031, active, settings.contacts.size), style = MaterialTheme.typography.titleMedium)
                            Text(modeLabel(settings.rules.global.mode) + if (settings.rules.global.mode == RingMode.SECOND_CALL) text(R.string.message_032, settings.rules.global.minutes) else "")
                            val quiet = settings.contacts.count { settings.rules.contacts[it.number]?.enabled != false && QuietHoursManager().isQuiet(now, settings.rules.periodsFor(it.number)) }
                            Text(if (settings.rules.global.ignoreQuiet) text(R.string.message_033) else if (quiet > 0) text(R.string.message_034, quiet) else text(R.string.message_035))
                        }
                    }
                    if (settings.configurationError) Text(text(R.string.message_036), color = MaterialTheme.colorScheme.error)
                    if (!backgroundExempt) BackgroundCard { requestBackground() }
                    else Text(text(R.string.message_037))
                    Text(text(R.string.message_038, toneName(audio.defaultTone), audio.volumePercent, if (audio.vibration) text(R.string.message_039) else text(R.string.message_193).lowercase()))
                    Button(onClick = vm::test, modifier = Modifier.fillMaxWidth()) { Text(text(R.string.message_011)) }
                    OutlinedButton(onClick = vm::stop, modifier = Modifier.fillMaxWidth()) { Text(text(R.string.message_040)) }
                    Text(text(R.string.message_041), style = MaterialTheme.typography.titleMedium)
                    Text(legacy(diagnostics.substringBefore("Lydtest må")), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { page = 3 }) { Text(text(R.string.message_043)) }
                }
                if (page == 1) {
                    Text(text(R.string.message_044))
                    settings.contacts.forEach { contact -> key(contact.number) {
                        val rule = settings.rules.contacts[contact.number] ?: ContactRules()
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToggleRow(contact.name.ifBlank { text(R.string.message_045) }, rule.enabled, { vm.pauseContact(contact.number, it) }, contact.number)
                                val mode = rule.mode ?: settings.rules.global.mode
                                Text(modeLabel(mode) + if (mode == RingMode.SECOND_CALL) text(R.string.message_032, rule.minutes ?: settings.rules.global.minutes) else "")
                                val periods = settings.rules.periodsFor(contact.number)
                                Text(if (periods.isEmpty()) text(R.string.message_046) else periods.joinToString { periodName(it) }, style = MaterialTheme.typography.bodySmall)
                                Text(text(R.string.message_047, audio.contactTones[contact.number]?.let(::toneName) ?: text(R.string.message_048)), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { soundContact = contact }) { Text(text(R.string.message_049)) }
                                Row {
                                    TextButton(onClick = { editingContact = contact }) { Text(text(R.string.message_050)) }
                                    TextButton(onClick = { deleteContact = contact }) { Text(text(R.string.message_051)) }
                                }
                            }
                        }
                    } }
                    if (settings.contacts.isEmpty()) Text(text(R.string.message_052))
                    Button(onClick = {
                        runCatching { contactPicker.launch(Intent(Intent.ACTION_PICK).setDataAndType(Phone.CONTENT_URI, Phone.CONTENT_TYPE)) }
                            .onFailure { vm.contactSelectionFailed() }
                    }, modifier = Modifier.fillMaxWidth()) { Text(text(R.string.message_053)) }
                    OutlinedTextField(number, { number = it }, label = { Text(text(R.string.message_054)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(region, { region = it.uppercase() }, label = { Text(text(R.string.message_055)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { vm.save(number, region) }) { Text(text(R.string.message_056)) }
                }
                if (page == 2) {
                    Text(text(R.string.message_284), style = MaterialTheme.typography.titleLarge)
                    val language = AppLanguage.choice(this@MainActivity)
                    OutlinedButton(onClick = { languageDialog = true }) {
                        Text(if (language == "system") text(R.string.message_286) else LanguagePolicy.supported[language] ?: text(R.string.message_286))
                    }
                    HorizontalDivider()
                    Text(text(R.string.message_057), style = MaterialTheme.typography.titleLarge)
                    Text(text(R.string.message_058))
                    RuleChoice(text(R.string.message_059), settings.rules.global.mode, RingMode.entries.map { it to modeLabel(it) }) {
                        mode -> vm.updateGlobal { it.copy(mode = mode) }
                    }
                    RuleChoice(text(R.string.message_060), settings.rules.global.minutes, repeatIntervals.sorted().map { it to text(R.string.message_061, it) }) {
                        minutes -> vm.updateGlobal { it.copy(minutes = minutes) }
                    }
                    Text(text(R.string.message_062), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text(text(R.string.message_063), style = MaterialTheme.typography.titleLarge)
                    ToggleRow(text(R.string.message_064), settings.rules.global.quietEnabled, { value -> vm.updateGlobal { it.copy(quietEnabled = value) } })
                    ToggleRow(text(R.string.message_065), settings.rules.global.ignoreQuiet, { value -> vm.updateGlobal { it.copy(ignoreQuiet = value) } }, text(R.string.message_066))
                    settings.rules.periods.forEach { period -> key(period.id) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                ToggleRow(period.name, period.enabled, { vm.savePeriod(period.copy(enabled = it)) }, periodLabel(period))
                                Row {
                                    TextButton(onClick = { editingPeriod = period; periodDialog = true }) { Text(text(R.string.message_067)) }
                                    TextButton(onClick = { deletePeriod = period }) { Text(text(R.string.message_068)) }
                                }
                            }
                        }
                    } }
                    if (settings.rules.periods.isEmpty()) Text(text(R.string.message_069))
                    OutlinedButton(onClick = { editingPeriod = null; periodDialog = true }) { Text(text(R.string.message_070)) }
                    HorizontalDivider()
                    Text(text(R.string.message_071), style = MaterialTheme.typography.titleLarge)
                    AudioControls(audio, importingTone, { pickTone(null) }, { pickTone(null, true) },
                        { vm.chooseSystemTone() }, vm::setVibration, vm::setAudioVolume, vm::test)
                    OutlinedButton(onClick = { runCatching { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) } }) { Text(text(R.string.message_072)) }
                    Text(text(R.string.message_073), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { resetDialog = true }) { Text(text(R.string.message_074)) }
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text(R.string.message_075), style = MaterialTheme.typography.titleLarge)
                    ToggleRow(text(R.string.message_076), updates.automatic, vm::automaticUpdates,
                        text(R.string.message_077))
                    if (!UpdateNotifications.allowed(this@MainActivity)) {
                        Text(text(R.string.message_078))
                        OutlinedButton(onClick = {
                            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                                permissions.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                            else runCatching { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
                        }) { Text(text(R.string.message_079)) }
                    }
                    UpdateCard(updates, { vm.checkUpdates(true) }, vm::downloadUpdate,
                        { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateSource.HOME))) } },
                        modifier = Modifier.bringIntoViewRequester(updateAnchor).onGloballyPositioned { updateAnchorPlaced = true },
                        pending = pendingUpdate, onInstall = { pendingUpdate?.let { openInstaller(it.id) } })
                    Text(text(R.string.message_080), style = MaterialTheme.typography.bodySmall)
                    Text(text(R.string.message_081), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (page == 4) NotificationAlarmsScreen()
                if (page == 3) {
                    Text(legacy(diagnostics))
                    Button(onClick = vm::refresh) { Text(text(R.string.message_082)) }
                    Text(text(R.string.message_083), style = MaterialTheme.typography.titleLarge)
                    Button(onClick = {
                        permissions.launch(buildList {
                            add(Manifest.permission.READ_PHONE_STATE); add(Manifest.permission.READ_CONTACTS)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }.toTypedArray())
                    }) { Text(text(R.string.message_084)) }
                    Button(onClick = {
                        val rm = getSystemService(RoleManager::class.java)
                        if (rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) role.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                    }) { Text(text(R.string.message_085)) }
                    Text(text(R.string.message_086), style = MaterialTheme.typography.bodySmall)
                    if (!backgroundExempt) BackgroundCard { requestBackground() }
                    OutlinedButton(onClick = { runCatching { backgroundSettings.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }) { Text(text(R.string.message_087)) }
                    Text(text(R.string.message_088))
                    HorizontalDivider()
                    Text(text(R.string.message_089), style = MaterialTheme.typography.titleLarge)
                    Text(text(R.string.message_090), style = MaterialTheme.typography.bodySmall)
                    Text(legacyLog(logs), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = vm::clearLog) { Text(text(R.string.message_091)) }
                    Text(text(R.string.message_092, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        soundContact?.let { contact -> ContactToneDialog(contact, audio, importingTone,
            { soundContact = null; pickTone(contact.number) },
            { soundContact = null; pickTone(contact.number, true) },
            { vm.chooseSystemTone(contact.number, inherit = true); soundContact = null },
            { vm.chooseSystemTone(contact.number); soundContact = null },
            { vm.testContactSound(contact.number) }, { soundContact = null }) }
        editingContact?.let { contact -> ContactEditor(contact, settings.rules, settings.region,
            onDismiss = { editingContact = null }, onSave = { raw, name, rule ->
                vm.renameContact(contact.number, raw, name, settings.region, rule); editingContact = null
            }) }
        if (periodDialog) QuietPeriodEditor(editingPeriod, { periodDialog = false }, { vm.savePeriod(it); periodDialog = false })
        deleteContact?.let { contact -> Confirmation(text(R.string.message_093), text(R.string.message_094, contact.name.ifBlank { contact.number }),
            { vm.removeContact(contact.number); deleteContact = null }, { deleteContact = null }) }
        deletePeriod?.let { period -> Confirmation(text(R.string.message_095), text(R.string.message_096, period.name),
            { vm.deletePeriod(period.id); deletePeriod = null }, { deletePeriod = null }) }
        if (resetDialog) Confirmation(text(R.string.message_097), text(R.string.message_098),
            { vm.resetRules(); resetDialog = false }, { resetDialog = false })
    }
}

@Composable
private fun BackgroundCard(onRequest: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text(R.string.message_099), style = MaterialTheme.typography.titleMedium)
            Text(text(R.string.message_100))
            Button(onClick = onRequest) { Text(text(R.string.message_099)) }
        }
    }
}

@Composable
private fun Confirmation(title: String, description: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(description) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(text(R.string.message_101)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text(R.string.message_102)) } })
}
