package no.nodkontakter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import no.nodkontakter.R
import no.nodkontakter.language.text
import no.nodkontakter.notificationalarms.NotificationAlarmAudio
import kotlin.math.roundToInt

@Composable
internal fun NotificationAlarmAudioControls(audio: NotificationAlarmAudio, importing: Boolean, active: Boolean,
    onChoose: () -> Unit, onFile: () -> Unit, onPhone: () -> Unit, onVolume: (Int) -> Unit, onTest: () -> Unit) {
    var volume by remember(audio.volumePercent) { mutableFloatStateOf(audio.volumePercent.toFloat()) }
    Text(text(R.string.alarm_audio_title), style = MaterialTheme.typography.titleLarge)
    Text(if (audio.fileName == null) text(R.string.alarm_phone_tone) else audio.title.ifBlank { text(R.string.alarm_selected_tone) })
    OutlinedButton(onClick = onChoose, enabled = !importing && !active) { Text(text(R.string.alarm_choose_tone)) }
    OutlinedButton(onClick = onFile, enabled = !importing && !active) { Text(text(R.string.message_003)) }
    if (audio.fileName != null) TextButton(onClick = onPhone, enabled = !importing) { Text(text(R.string.alarm_use_phone)) }
    if (importing) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text(text(R.string.alarm_audio_importing)) }
    Text(text(R.string.alarm_audio_volume, volume.roundToInt()), style = MaterialTheme.typography.titleMedium)
    Slider(value = volume, onValueChange = { volume = it }, onValueChangeFinished = { onVolume(volume.roundToInt()) },
        valueRange = 0f..100f, steps = 19, enabled = !importing)
    Text(text(R.string.alarm_audio_help), style = MaterialTheme.typography.bodySmall)
    Text(text(R.string.alarm_audio_future), style = MaterialTheme.typography.bodySmall)
    if (audio.volumePercent == 0) Text(text(R.string.alarm_audio_muted), color = MaterialTheme.colorScheme.error)
    Button(onClick = onTest, enabled = !importing && !active) { Text(text(R.string.alarm_test)) }
}
