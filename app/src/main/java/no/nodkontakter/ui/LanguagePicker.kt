package no.nodkontakter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import no.nodkontakter.R
import no.nodkontakter.language.*

@Composable
internal fun LanguagePicker(firstRun: Boolean, onDismiss: () -> Unit, onSave: (String) -> Boolean) {
    val context = LocalContext.current
    var choice by remember { mutableStateOf(if (firstRun) LanguagePolicy.resolve(AppLanguage.systemTag()) else AppLanguage.choice(context)) }
    var saveFailed by remember { mutableStateOf(false) }
    fun label(id: Int) = if (firstRun) AppStrings.english(id) else text(id)
    AlertDialog(onDismissRequest = { if (!firstRun) onDismiss() }, title = { Text(label(R.string.message_285)) },
        text = {
            Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label(R.string.message_287))
                if (saveFailed) Text(label(R.string.message_128), color = MaterialTheme.colorScheme.error)
                val choices = linkedMapOf("system" to label(R.string.message_286)) + LanguagePolicy.supported
                choices.forEach { (tag, name) ->
                    Row {
                        RadioButton(selected = choice == tag, onClick = { choice = tag })
                        TextButton(onClick = { choice = tag }, modifier = Modifier.weight(1f)) { Text(name) }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { saveFailed = !onSave(choice) }) { Text(if (firstRun) "Continue" else label(R.string.message_173)) } },
        dismissButton = { if (!firstRun) TextButton(onClick = onDismiss) { Text(label(R.string.message_102)) } })
}
