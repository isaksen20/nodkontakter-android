package no.nodkontakter.ui

import no.nodkontakter.R
import no.nodkontakter.language.*

import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import no.nodkontakter.domain.*
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

internal val dayLabels: List<String> get() = listOf(text(R.string.message_136), text(R.string.message_137), text(R.string.message_138), text(R.string.message_139), text(R.string.message_140), text(R.string.message_141), text(R.string.message_142))
internal fun modeLabel(mode: RingMode) = if (mode == RingMode.IMMEDIATE) text(R.string.message_143) else text(R.string.message_144)
internal fun periodLabel(period: QuietPeriod): String =
    period.days.sortedBy { it.value }.joinToString(" ") { dayLabels[it.value - 1] } + " · ${period.start}–${period.end}"

@Composable
internal fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, detail: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked, onChange)
    }
}

@Composable
internal fun <T> RuleChoice(title: String, selected: T, choices: List<Pair<T, String>>, onChange: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(choices.firstOrNull { it.first == selected }?.second ?: text(R.string.message_146))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { (value, label) ->
                    DropdownMenuItem(text = { Text(if (value == selected) "✓ ${label}" else label) }, onClick = { onChange(value); expanded = false })
                }
            }
        }
    }
}

@Composable
internal fun ContactEditor(contact: EmergencyContact, configuration: RuleConfiguration, region: String,
                           onDismiss: () -> Unit, onSave: (String, String, ContactRules) -> Unit) {
    var name by remember(contact.number) { mutableStateOf(contact.name) }
    var number by remember(contact.number) { mutableStateOf(contact.number) }
    var rule by remember(contact.number) { mutableStateOf(configuration.contacts[contact.number] ?: ContactRules()) }
    val context = LocalContext.current
    var dailyQuietEnabled by remember(contact.number) { mutableStateOf(rule.dailyQuiet != null) }
    var dailyStart by remember(contact.number) { mutableStateOf(rule.dailyQuiet?.start ?: LocalTime.of(22, 0)) }
    var dailyEnd by remember(contact.number) { mutableStateOf(rule.dailyQuiet?.end ?: LocalTime.of(7, 0)) }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(text(R.string.message_148)) }, text = {
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text(text(R.string.message_149)) }, singleLine = true)
            OutlinedTextField(number, { number = it }, label = { Text(text(R.string.message_150)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
            ToggleRow(text(R.string.message_151), rule.enabled, { rule = rule.copy(enabled = it) })
            RuleChoice(text(R.string.message_152), rule.mode, listOf(null to text(R.string.message_153, modeLabel(configuration.global.mode).lowercase())) +
                RingMode.entries.map { it to modeLabel(it) }) { rule = rule.copy(mode = it) }
            RuleChoice(text(R.string.message_154), rule.minutes, listOf(null to text(R.string.message_155, configuration.global.minutes)) +
                repeatIntervals.sorted().map { it to text(R.string.message_061, it) }) { rule = rule.copy(minutes = it) }
            HorizontalDivider()
            Text(text(R.string.message_156), style = MaterialTheme.typography.titleSmall)
            ToggleRow(text(R.string.message_157), dailyQuietEnabled, { dailyQuietEnabled = it },
                text(R.string.message_158))
            if (dailyQuietEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute -> dailyStart = LocalTime.of(hour, minute) },
                            dailyStart.hour, dailyStart.minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text(text(R.string.message_159, dailyStart)) }
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute -> dailyEnd = LocalTime.of(hour, minute) },
                            dailyEnd.hour, dailyEnd.minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text(text(R.string.message_160, dailyEnd)) }
                }
                Text(text(R.string.message_161),
                    style = MaterialTheme.typography.bodySmall)
                Text(when {
                    dailyStart == dailyEnd -> text(R.string.message_162)
                    dailyEnd < dailyStart -> text(R.string.message_163)
                    else -> text(R.string.message_164, dailyStart, dailyEnd)
                }, style = MaterialTheme.typography.bodySmall)
                if (configuration.global.ignoreQuiet) Text(text(R.string.message_165),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
            RuleChoice(text(R.string.message_166), rule.quietPolicy, listOf(
                QuietPolicy.GLOBAL to text(R.string.message_167),
                QuietPolicy.SELECTED to text(R.string.message_168),
                QuietPolicy.NONE to text(R.string.message_169)
            )) { rule = rule.copy(quietPolicy = it) }
            if (rule.quietPolicy == QuietPolicy.SELECTED) {
                if (configuration.periods.isEmpty()) Text(text(R.string.message_170))
                configuration.periods.forEach { period ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(period.id in rule.quietIds, { chosen ->
                            rule = rule.copy(quietIds = if (chosen) rule.quietIds + period.id else rule.quietIds - period.id)
                        })
                        Column { Text(period.name + if (period.enabled) "" else text(R.string.message_171)); Text(periodLabel(period), style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (rule.quietIds.isEmpty()) Text(text(R.string.message_172), style = MaterialTheme.typography.bodySmall)
            }
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            if (PhoneNumberNormalizer().normalize(number, region) == null) error = text(R.string.message_130)
            else onSave(number, name, rule.copy(dailyQuiet = if (dailyQuietEnabled) DailyQuietPeriod(dailyStart, dailyEnd) else null))
        }) { Text(text(R.string.message_173)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(text(R.string.message_102)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuietPeriodEditor(period: QuietPeriod?, onDismiss: () -> Unit, onSave: (QuietPeriod) -> Unit) {
    val id = remember { period?.id ?: UUID.randomUUID().toString() }
    var name by remember { mutableStateOf(period?.name ?: "") }
    var start by remember { mutableStateOf(period?.start?.toString() ?: "22:00") }
    var end by remember { mutableStateOf(period?.end?.toString() ?: "06:00") }
    var days by remember { mutableStateOf(period?.days ?: DayOfWeek.entries.take(5).toSet()) }
    var enabled by remember { mutableStateOf(period?.enabled ?: true) }
    var error by remember { mutableStateOf("") }
    fun parseClock(value: String): LocalTime? = runCatching {
        val parts = value.trim().split(':'); require(parts.size == 2)
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (period == null) text(R.string.message_174) else text(R.string.message_175)) }, text = {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text(text(R.string.message_176)) }, singleLine = true)
            ToggleRow(text(R.string.message_177), enabled, { enabled = it })
            OutlinedTextField(start, { start = it }, label = { Text(text(R.string.message_178)) }, singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text(text(R.string.message_179)) }, singleLine = true)
            Text(text(R.string.message_180), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(day in days, onClick = { days = if (day in days) days - day else days + day }, label = { Text(dayLabels[day.value - 1]) })
                }
            }
            Text(text(R.string.message_181), style = MaterialTheme.typography.bodySmall)
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            val from = parseClock(start); val until = parseClock(end)
            if (from == null || until == null || days.isEmpty()) error = text(R.string.message_182)
            else onSave(QuietPeriod(id, name.trim().ifBlank { text(R.string.message_183) }, days, from, until, enabled))
        }) { Text(text(R.string.message_173)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(text(R.string.message_102)) } })
}
