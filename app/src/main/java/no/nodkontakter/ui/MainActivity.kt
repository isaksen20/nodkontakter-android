package no.nodkontakter.ui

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
        else mainVm.message.value = "Installasjon er ikke tillatt ennå. Trykk Installer når du vil prøve igjen."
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
                    installPermission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                } else {
                    val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.updates", file)
                    UpdateNotifications.cancelReady(this@MainActivity)
                    installer.launch(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        .apply { clipData = ClipData.newRawUri("Oppdatering", uri) }
                        .putExtra(Intent.EXTRA_RETURN_RESULT, true))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { mainVm.installFlowActive = false; throw cancelled }
              catch (_: Exception) {
                permissionDownloadId = -1L; mainVm.installFlowActive = false
                mainVm.message.value = "Kunne ikke åpne installasjonen. Prøv Installer igjen, eller last ned oppdateringen på nytt."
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
                AppScreen()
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
            }.onFailure { vm.message.value = "Ringetonevelgeren kunne ikke åpnes. Prøv Velg lydfil." }
        }
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.refresh() }
        val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
        val backgroundSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }
        val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) result.data?.data?.let { vm.addFromContact(it, region) } ?: vm.contactSelectionFailed()
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) { if (message.isNotBlank()) snackbar.showSnackbar(message) }
        fun requestBackground() {
            runCatching { backgroundSettings.launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) }
                .onFailure { runCatching { backgroundSettings.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    .onFailure { vm.backgroundSettingsUnavailable() } }
        }
        val scrollState = remember(page) { ScrollState(0) }
        LaunchedEffect(page) { if (page != 2) updateAnchorPlaced = false }
        BackHandler(enabled = page != 0) { page = 0 }
        val titles = listOf("Oversikt", "Nødkontakter", "Innstillinger", "Diagnostikk")
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }, bottomBar = {
            NavigationBar {
                titles.forEachIndexed { index, title ->
                    NavigationBarItem(selected = page == index, onClick = { page = index },
                        icon = { Text(listOf("⌂", "♡", "⚙", "ⓘ")[index]) }, label = { Text(title) })
                }
            }
        }) { padding ->
            Column(Modifier.padding(padding).consumeWindowInsets(padding).verticalScroll(scrollState)
                .padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (page == 0) "Nødkontakter" else titles[page], style = MaterialTheme.typography.headlineLarge)
                if (page == 0) {
                    Text("Viktige anrop, på dine vilkår", style = MaterialTheme.typography.bodyLarge)
                    if (updates.update != null) UpdateCard(updates, { vm.checkUpdates(true) }, vm::downloadUpdate,
                        { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateSource.HOME))) } },
                        pending = pendingUpdate, onInstall = { pendingUpdate?.let { openInstaller(it.id) } })
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ToggleRow("Emergency Bypass", settings.enabled, vm::toggle,
                                if (settings.enabled) "Aktivert – følger reglene nedenfor" else "Slå på for prioriterte anrop")
                            val active = settings.contacts.count { settings.rules.contacts[it.number]?.enabled != false }
                            Text("$active aktive av ${settings.contacts.size} nødkontakter", style = MaterialTheme.typography.titleMedium)
                            Text(modeLabel(settings.rules.global.mode) + if (settings.rules.global.mode == RingMode.SECOND_CALL) " · ${settings.rules.global.minutes} minutter" else "")
                            val quiet = settings.contacts.count { settings.rules.contacts[it.number]?.enabled != false && QuietHoursManager().isQuiet(now, settings.rules.periodsFor(it.number)) }
                            Text(if (settings.rules.global.ignoreQuiet) "Stilleperioder er manuelt overstyrt" else if (quiet > 0) "Stilleperiode gjelder $quiet kontakt(er) nå" else "Ingen aktive stilleperioder nå")
                        }
                    }
                    if (settings.configurationError) Text("Reglene kunne ikke leses. Funksjonen er satt på pause. Du kan tilbakestille nye regler i Innstillinger.", color = MaterialTheme.colorScheme.error)
                    if (!backgroundExempt) BackgroundCard { requestBackground() }
                    else Text("✓ Batteriunntak gitt for oppstart ved anrop")
                    Text("${audio.defaultTone.name} · ${audio.volumePercent} % · Vibrering ${if (audio.vibration) "på" else "av"}")
                    Button(onClick = vm::test, modifier = Modifier.fillMaxWidth()) { Text("Test lyd og vibrering · 5 sekunder") }
                    OutlinedButton(onClick = vm::stop, modifier = Modifier.fillMaxWidth()) { Text("Stopp ekstra lyd nå") }
                    Text("Tillatelser og systemstatus", style = MaterialTheme.typography.titleMedium)
                    Text(diagnostics.substringBefore("Lydtest må"), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { page = 3 }) { Text("Åpne diagnostikk og oppsett") }
                }
                if (page == 1) {
                    Text("Alle numrene du legger til, kan prioriteres. Bruk bryteren for å sette en kontakt på pause.")
                    settings.contacts.forEach { contact -> key(contact.number) {
                        val rule = settings.rules.contacts[contact.number] ?: ContactRules()
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToggleRow(contact.name.ifBlank { "Nødkontakt" }, rule.enabled, { vm.pauseContact(contact.number, it) }, contact.number)
                                val mode = rule.mode ?: settings.rules.global.mode
                                Text(modeLabel(mode) + if (mode == RingMode.SECOND_CALL) " · ${rule.minutes ?: settings.rules.global.minutes} minutter" else "")
                                val periods = settings.rules.periodsFor(contact.number)
                                Text(if (periods.isEmpty()) "Ingen stilleperioder" else periods.joinToString { it.name }, style = MaterialTheme.typography.bodySmall)
                                Text("Ringetone: ${audio.contactTones[contact.number]?.name ?: "Bruk standard"}", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { soundContact = contact }) { Text("Ringetone og lydtest") }
                                Row {
                                    TextButton(onClick = { editingContact = contact }) { Text("Rediger og velg regler") }
                                    TextButton(onClick = { deleteContact = contact }) { Text("Fjern") }
                                }
                            }
                        }
                    } }
                    if (settings.contacts.isEmpty()) Text("Ingen nødkontakter ennå. Legg til den første nedenfor.")
                    Button(onClick = {
                        runCatching { contactPicker.launch(Intent(Intent.ACTION_PICK).setDataAndType(Phone.CONTENT_URI, Phone.CONTENT_TYPE)) }
                            .onFailure { vm.contactSelectionFailed() }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Legg til fra kontakter") }
                    OutlinedTextField(number, { number = it }, label = { Text("Eller skriv telefonnummer") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(region, { region = it.uppercase() }, label = { Text("Land for nasjonale numre (NO = Norge)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { vm.save(number, region) }) { Text("Legg til nummer") }
                }
                if (page == 2) {
                    Text("Standardregler", style = MaterialTheme.typography.titleLarge)
                    Text("Gjelder kontakter som ikke har valgt egne regler.")
                    RuleChoice("Ring gjennom", settings.rules.global.mode, RingMode.entries.map { it to modeLabel(it) }) {
                        mode -> vm.updateGlobal { it.copy(mode = mode) }
                    }
                    RuleChoice("Intervall mellom to anrop", settings.rules.global.minutes, repeatIntervals.sorted().map { it to "$it minutter" }) {
                        minutes -> vm.updateGlobal { it.copy(minutes = minutes) }
                    }
                    Text("Kravet gjelder bare ekstra lyd. Telefonappen kan fortsatt ringe normalt, også hvis Androids egen funksjon for gjentatte anrop er aktiv.", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text("Stilleperioder", style = MaterialTheme.typography.titleLarge)
                    ToggleRow("Globale stilleperioder", settings.rules.global.quietEnabled, { value -> vm.updateGlobal { it.copy(quietEnabled = value) } })
                    ToggleRow("Ignorer alle stilleperioder", settings.rules.global.ignoreQuiet, { value -> vm.updateGlobal { it.copy(ignoreQuiet = value) } }, "Manuell overstyring til du slår denne av igjen")
                    settings.rules.periods.forEach { period -> key(period.id) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                ToggleRow(period.name, period.enabled, { vm.savePeriod(period.copy(enabled = it)) }, periodLabel(period))
                                Row {
                                    TextButton(onClick = { editingPeriod = period; periodDialog = true }) { Text("Rediger") }
                                    TextButton(onClick = { deletePeriod = period }) { Text("Slett") }
                                }
                            }
                        }
                    } }
                    if (settings.rules.periods.isEmpty()) Text("Ingen perioder opprettet. Tidsstyring er av som standard.")
                    OutlinedButton(onClick = { editingPeriod = null; periodDialog = true }) { Text("Legg til stilleperiode") }
                    HorizontalDivider()
                    Text("Lyd", style = MaterialTheme.typography.titleLarge)
                    AudioControls(audio, importingTone, { pickTone(null) }, { pickTone(null, true) },
                        { vm.chooseSystemTone() }, vm::setVibration, vm::setAudioVolume, vm::test)
                    OutlinedButton(onClick = { runCatching { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) } }) { Text("Telefonens lydinnstillinger") }
                    Text("Ingen bakgrunnstjeneste kjører mellom anrop. Flere aktive SIM, samtale venter og skjult nummer støttes fortsatt ikke. Ikke forstyrr er ikke prioritert i denne versjonen.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { resetDialog = true }) { Text("Tilbakestill nye regler") }
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Appoppdateringer", style = MaterialTheme.typography.titleLarge)
                    ToggleRow("Sjekk automatisk etter oppdateringer", updates.automatic, vm::automaticUpdates,
                        "Sjekker også i bakgrunnen omtrent én gang per døgn, med internett og tilstrekkelig batteri. Android kan utsette sjekken.")
                    if (!UpdateNotifications.allowed(this@MainActivity)) {
                        Text("Tillat varsler for å få beskjed om nye versjoner.")
                        OutlinedButton(onClick = {
                            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                                permissions.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                            else runCatching { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
                        }) { Text("Tillat oppdateringsvarsler") }
                    }
                    UpdateCard(updates, { vm.checkUpdates(true) }, vm::downloadUpdate,
                        { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateSource.HOME))) } },
                        modifier = Modifier.bringIntoViewRequester(updateAnchor).onGloballyPositioned { updateAnchorPlaced = true },
                        pending = pendingUpdate, onInstall = { pendingUpdate?.let { openInstaller(it.id) } })
                    Text("Android ber deg bekrefte installasjonen. Hvis du forlater appen under nedlasting, får du et varsel når oppdateringen er klar.", style = MaterialTheme.typography.bodySmall)
                    Text("Kun versjonsinformasjon hentes fra GitHub. Kontakter og innstillinger forblir på telefonen.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (page == 3) {
                    Text(diagnostics)
                    Button(onClick = vm::refresh) { Text("Oppdater status") }
                    Text("Oppsett", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = {
                        permissions.launch(buildList {
                            add(Manifest.permission.READ_PHONE_STATE); add(Manifest.permission.READ_CONTACTS)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }.toTypedArray())
                    }) { Text("Gi nødvendige tillatelser") }
                    Button(onClick = {
                        val rm = getSystemService(RoleManager::class.java)
                        if (rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) role.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                    }) { Text("Velg anropsfiltrering") }
                    Text("Anropsfiltrering beholder den vanlige telefonappen, men erstatter en eventuell annen filtreringsapp. Kontakttilgang trengs også for at Android skal sende anrop fra lagrede kontakter.", style = MaterialTheme.typography.bodySmall)
                    if (!backgroundExempt) BackgroundCard { requestBackground() }
                    OutlinedButton(onClick = { runCatching { backgroundSettings.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }) { Text("Åpne batteriinnstillinger") }
                    Text("Ved startfeil: kontroller også produsentens valg for bakgrunnsaktivitet. Lydtest i åpen app beviser ikke funksjon med låst skjerm.")
                    HorizontalDivider()
                    Text("Lokal testlogg", style = MaterialTheme.typography.titleLarge)
                    Text("Maks. 60 hendelser. Ingen telefonnumre eller kontaktnavn lagres her.", style = MaterialTheme.typography.bodySmall)
                    Text(logs, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = vm::clearLog) { Text("Slett logg") }
                    Text("Versjon ${BuildConfig.VERSION_NAME} · Lokal lagring · Ingen konto eller reklame", style = MaterialTheme.typography.labelSmall)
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
        deleteContact?.let { contact -> Confirmation("Fjern nødkontakt?", "${contact.name.ifBlank { contact.number }} fjernes fra prioriterte anrop.",
            { vm.removeContact(contact.number); deleteContact = null }, { deleteContact = null }) }
        deletePeriod?.let { period -> Confirmation("Slett stilleperiode?", "${period.name} slettes også fra kontaktenes individuelle tidsplaner.",
            { vm.deletePeriod(period.id); deletePeriod = null }, { deletePeriod = null }) }
        if (resetDialog) Confirmation("Tilbakestill nye regler?", "Alle kontakter ringer gjennom på første anrop uten stilleperioder, som i 0.3. Nødkontakter og lydoppsett beholdes.",
            { vm.resetRules(); resetDialog = false }, { resetDialog = false })
    }
}

@Composable
private fun BackgroundCard(onRequest: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tillat oppstart ved anrop", style = MaterialTheme.typography.titleMedium)
            Text("Android kan ellers stoppe både ringetone og vibrering når appen er lukket. Godkjenn batteriunntaket i systemdialogen.")
            Button(onClick = onRequest) { Text("Tillat oppstart ved anrop") }
        }
    }
}

@Composable
private fun Confirmation(title: String, description: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(description) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Bekreft") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Avbryt") } })
}
