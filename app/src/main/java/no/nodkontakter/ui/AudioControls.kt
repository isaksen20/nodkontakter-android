package no.nodkontakter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import no.nodkontakter.domain.*
import kotlin.math.roundToInt

@Composable
internal fun AudioControls(settings: AudioSettings, importing: Boolean, onPickTone: () -> Unit,
                           onPickFile: () -> Unit, onUsePhone: () -> Unit, onVibration: (Boolean) -> Unit,
                           onVolume: (Int) -> Unit, onTest: () -> Unit) {
    var volume by remember(settings.volumePercent) { mutableFloatStateOf(settings.volumePercent.toFloat()) }
    Text("Standardringetone", style = MaterialTheme.typography.titleMedium)
    Text(settings.defaultTone.name)
    Text("Ingen egen standardringetone betyr at telefonens valgte ringetone brukes. Kontakter uten egen ringetone følger dette valget.", style = MaterialTheme.typography.bodySmall)
    Button(onClick = onPickTone, enabled = !importing) { Text("Velg ringetone") }
    OutlinedButton(onClick = onPickFile, enabled = !importing) { Text("Velg lydfil") }
    if (settings.defaultTone.fileName != null) TextButton(onClick = onUsePhone) { Text("Fjern egen standard – bruk telefonens") }
    if (importing) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Lagrer ringetone …") }
    ToggleRow("Vibrering", settings.vibration, onVibration, "Gjelder appens ekstra varsling for nødkontakter")
    Text("Lydstyrke i appen: ${volume.roundToInt()} %", style = MaterialTheme.typography.titleMedium)
    Slider(value = volume, onValueChange = { volume = it }, onValueChangeFinished = { onVolume(volume.roundToInt()) },
        valueRange = 0f..100f, steps = 19)
    Text("100 % bruker gjeldende alarmvolum; lavere verdi demper bare appens lyd. Appen endrer ikke systemvolumet. Alarmvolum på null gir fortsatt ingen lyd.", style = MaterialTheme.typography.bodySmall)
    if (settings.volumePercent == 0 && !settings.vibration) Text("Både lyd og vibrering er slått av for appens ekstra varsling.", color = MaterialTheme.colorScheme.error)
    Button(onClick = onTest, enabled = !importing) { Text("Test lyd og vibrering · 5 sekunder") }
}

@Composable
internal fun ContactToneDialog(contact: EmergencyContact, settings: AudioSettings, importing: Boolean,
                               onPickTone: () -> Unit, onPickFile: () -> Unit,
                               onInherit: () -> Unit, onUsePhone: () -> Unit, onTest: () -> Unit, onDismiss: () -> Unit) {
    val own = settings.contactTones[contact.number]
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Ringetone for ${contact.name.ifBlank { contact.number }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (own == null) "Bruker standard: ${settings.defaultTone.name}" else own.name)
                Text("Vibrering og lydstyrke følger appens felles lydinnstillinger.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = onPickTone, enabled = !importing) { Text("Velg egen ringetone") }
                OutlinedButton(onClick = onPickFile, enabled = !importing) { Text("Velg lydfil") }
                TextButton(onClick = onInherit) { Text("Bruk appens standardringetone") }
                TextButton(onClick = onUsePhone) { Text("Bruk telefonens ringetone") }
                OutlinedButton(onClick = onTest, enabled = !importing) { Text("Test kontaktens lyd") }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Lukk") } })
}
