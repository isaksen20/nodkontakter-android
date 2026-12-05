package no.nodkontakter.ui

import no.nodkontakter.R
import no.nodkontakter.language.*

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
            Text("${LanguagePolicy.appName(AppLanguage.systemTag())} ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            Text(legacy(state.message))
            if (state.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
            val active = pending?.takeIf { UpdateFlow.eligible(it.update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT) }
            when (active?.stage) {
                DownloadStage.DOWNLOADING -> { Text(text(R.string.message_185)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                DownloadStage.VERIFYING -> { Text(text(R.string.message_186)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                DownloadStage.READY -> Button(onClick = onInstall) { Text(text(R.string.message_187, active.update.versionName)) }
                DownloadStage.FAILED -> Text(active.error?.let(::legacy) ?: text(R.string.message_188))
                null -> Unit
            }
            state.update?.takeIf { it.minSdk <= Build.VERSION.SDK_INT }?.let { update ->
                if (active == null || active.stage == DownloadStage.FAILED) Button(onClick = onDownload, enabled = !state.downloading) {
                    Text(if (state.downloading) text(R.string.message_189) else text(R.string.message_190, update.versionName, update.size / 1_000_000))
                }
            }
            OutlinedButton(onClick = onCheck, enabled = !state.checking) { Text(text(R.string.message_191)) }
            TextButton(onClick = onGitHub) { Text(text(R.string.message_192)) }
        }
    }
}
