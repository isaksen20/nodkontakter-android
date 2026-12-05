package no.nodkontakter.ui

import no.nodkontakter.R
import no.nodkontakter.language.*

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
    Text(text(R.string.message_000), style = MaterialTheme.typography.titleMedium)
    Text(toneName(settings.defaultTone))
    Text(text(R.string.message_001), style = MaterialTheme.typography.bodySmall)
    Button(onClick = onPickTone, enabled = !importing) { Text(text(R.string.message_002)) }
    OutlinedButton(onClick = onPickFile, enabled = !importing) { Text(text(R.string.message_003)) }
    if (settings.defaultTone.fileName != null) TextButton(onClick = onUsePhone) { Text(text(R.string.message_004)) }
    if (importing) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text(text(R.string.message_005)) }
    ToggleRow(text(R.string.message_006), settings.vibration, onVibration, text(R.string.message_007))
    Text(text(R.string.message_008, volume.roundToInt()), style = MaterialTheme.typography.titleMedium)
    Slider(value = volume, onValueChange = { volume = it }, onValueChangeFinished = { onVolume(volume.roundToInt()) },
        valueRange = 0f..100f, steps = 19)
    Text(text(R.string.message_009), style = MaterialTheme.typography.bodySmall)
    if (settings.volumePercent == 0 && !settings.vibration) Text(text(R.string.message_010), color = MaterialTheme.colorScheme.error)
    Button(onClick = onTest, enabled = !importing) { Text(text(R.string.message_011)) }
}

@Composable
internal fun ContactToneDialog(contact: EmergencyContact, settings: AudioSettings, importing: Boolean,
                               onPickTone: () -> Unit, onPickFile: () -> Unit,
                               onInherit: () -> Unit, onUsePhone: () -> Unit, onTest: () -> Unit, onDismiss: () -> Unit) {
    val own = settings.contactTones[contact.number]
    AlertDialog(onDismissRequest = onDismiss, title = { Text(text(R.string.message_012, contact.name.ifBlank { contact.number })) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (own == null) text(R.string.message_013, toneName(settings.defaultTone)) else toneName(own))
                Text(text(R.string.message_014), style = MaterialTheme.typography.bodySmall)
                Button(onClick = onPickTone, enabled = !importing) { Text(text(R.string.message_015)) }
                OutlinedButton(onClick = onPickFile, enabled = !importing) { Text(text(R.string.message_003)) }
                TextButton(onClick = onInherit) { Text(text(R.string.message_016)) }
                TextButton(onClick = onUsePhone) { Text(text(R.string.message_017)) }
                OutlinedButton(onClick = onTest, enabled = !importing) { Text(text(R.string.message_018)) }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text(text(R.string.message_019)) } })
}
