package no.nodkontakter.ui

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import no.nodkontakter.BuildConfig
import no.nodkontakter.updates.*

@Composable
internal fun UpdateCard(state: UpdateUiState, onCheck: () -> Unit, onDownload: () -> Unit,
                        onGitHub: () -> Unit,
                        modifier: Modifier = Modifier, pending: PendingUpdateDownload? = null, onInstall: () -> Unit = {}) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nødkontakter ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            Text(state.message)
            if (state.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
            val active = pending?.takeIf { UpdateFlow.eligible(it.update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT) }
            when (active?.stage) {
                DownloadStage.DOWNLOADING -> { Text("Laster ned oppdateringen …"); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                DownloadStage.VERIFYING -> { Text("Kontrollerer oppdateringen …"); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                DownloadStage.READY -> Button(onClick = onInstall) { Text("Installer ${active.update.versionName}") }
                DownloadStage.FAILED -> Text(active.error ?: "Nedlastingen feilet. Prøv igjen.")
                null -> Unit
            }
            state.update?.takeIf { it.minSdk <= Build.VERSION.SDK_INT }?.let { update ->
                if (active == null || active.stage == DownloadStage.FAILED) Button(onClick = onDownload, enabled = !state.downloading) {
                    Text(if (state.downloading) "Starter nedlasting …" else "Last ned ${update.versionName} (${update.size / 1_000_000} MB)")
                }
            }
            OutlinedButton(onClick = onCheck, enabled = !state.checking) { Text("Sjekk etter oppdateringer") }
            TextButton(onClick = onGitHub) { Text("Kildekode og versjoner på GitHub") }
        }
    }
}
