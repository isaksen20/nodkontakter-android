package no.nodkontakter.ui

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import no.nodkontakter.BuildConfig
import no.nodkontakter.updates.UpdateUiState

@Composable
internal fun UpdateCard(state: UpdateUiState, onCheck: () -> Unit, onDownload: () -> Unit,
                        onDownloads: () -> Unit, onGitHub: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nødkontakter ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            Text(state.message)
            if (state.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.update?.takeIf { it.minSdk <= Build.VERSION.SDK_INT }?.let { update ->
                Button(onClick = onDownload, enabled = !state.downloading && !state.downloadEnqueued) {
                    Text(if (state.downloading) "Starter nedlasting …" else "Last ned ${update.versionName} (${update.size / 1_000_000} MB)")
                }
            }
            if (state.downloadEnqueued) OutlinedButton(onClick = onDownloads) { Text("Åpne nedlastinger") }
            OutlinedButton(onClick = onCheck, enabled = !state.checking) { Text("Sjekk etter oppdateringer") }
            TextButton(onClick = onGitHub) { Text("Kildekode og versjoner på GitHub") }
        }
    }
}
