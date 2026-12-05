package no.nodkontakter.ui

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

internal val dayLabels = listOf("Man", "Tir", "Ons", "Tor", "Fre", "Lør", "Søn")
internal fun modeLabel(mode: RingMode) = if (mode == RingMode.IMMEDIATE) "Ved første anrop" else "Krev to anrop"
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
                Text(choices.firstOrNull { it.first == selected }?.second ?: "Velg")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { (value, label) ->
                    DropdownMenuItem(text = { Text(if (value == selected) "✓ $label" else label) }, onClick = { onChange(value); expanded = false })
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
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Rediger nødkontakt") }, text = {
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Navn") }, singleLine = true)
            OutlinedTextField(number, { number = it }, label = { Text("Telefonnummer") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
            ToggleRow("Kontakt aktiv", rule.enabled, { rule = rule.copy(enabled = it) })
            RuleChoice("Ringeregel", rule.mode, listOf(null to "Bruk standard (${modeLabel(configuration.global.mode).lowercase()})") +
                RingMode.entries.map { it to modeLabel(it) }) { rule = rule.copy(mode = it) }
            RuleChoice("Intervall", rule.minutes, listOf(null to "Bruk standard (${configuration.global.minutes} minutter)") +
                repeatIntervals.sorted().map { it to "$it minutter" }) { rule = rule.copy(minutes = it) }
            HorizontalDivider()
            Text("Stilleperiode for denne kontakten", style = MaterialTheme.typography.titleSmall)
            ToggleRow("Eget tidsrom uten ekstra lyd", dailyQuietEnabled, { dailyQuietEnabled = it },
                "Gjelder hver dag, bare denne nødkontakten.")
            if (dailyQuietEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute -> dailyStart = LocalTime.of(hour, minute) },
                            dailyStart.hour, dailyStart.minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text("Fra $dailyStart") }
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute -> dailyEnd = LocalTime.of(hour, minute) },
                            dailyEnd.hour, dailyEnd.minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text("Til $dailyEnd") }
                }
                Text("Appens ekstra lyd og vibrering er av i dette tidsrommet. Anropet kommer fortsatt frem i telefonappen.",
                    style = MaterialTheme.typography.bodySmall)
                Text(when {
                    dailyStart == dailyEnd -> "Like klokkeslett betyr stille hele døgnet."
                    dailyEnd < dailyStart -> "Tidsrommet varer til neste morgen."
                    else -> "Lyden er av fra og med $dailyStart til $dailyEnd."
                }, style = MaterialTheme.typography.bodySmall)
                if (configuration.global.ignoreQuiet) Text("Stilleperioder er overstyrt i Innstillinger. Slå av overstyringen for at dette tidsrommet skal gjelde.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
            RuleChoice("Andre stilleperioder", rule.quietPolicy, listOf(
                QuietPolicy.GLOBAL to "Bruk globale stilleperioder",
                QuietPolicy.SELECTED to "Velg egne stilleperioder",
                QuietPolicy.NONE to "Ingen andre stilleperioder"
            )) { rule = rule.copy(quietPolicy = it) }
            if (rule.quietPolicy == QuietPolicy.SELECTED) {
                if (configuration.periods.isEmpty()) Text("Opprett stilleperioder i Innstillinger først.")
                configuration.periods.forEach { period ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(period.id in rule.quietIds, { chosen ->
                            rule = rule.copy(quietIds = if (chosen) rule.quietIds + period.id else rule.quietIds - period.id)
                        })
                        Column { Text(period.name + if (period.enabled) "" else " (av)"); Text(periodLabel(period), style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (rule.quietIds.isEmpty()) Text("Ingen andre perioder valgt.", style = MaterialTheme.typography.bodySmall)
            }
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            if (PhoneNumberNormalizer().normalize(number, region) == null) error = "Skriv et gyldig telefonnummer."
            else onSave(number, name, rule.copy(dailyQuiet = if (dailyQuietEnabled) DailyQuietPeriod(dailyStart, dailyEnd) else null))
        }) { Text("Lagre") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Avbryt") } })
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
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (period == null) "Ny stilleperiode" else "Rediger stilleperiode") }, text = {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Navn, for eksempel Natt") }, singleLine = true)
            ToggleRow("Aktiv", enabled, { enabled = it })
            OutlinedTextField(start, { start = it }, label = { Text("Fra, TT:MM") }, singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text("Til, TT:MM") }, singleLine = true)
            Text("Ukedager når perioden starter", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(day in days, onClick = { days = if (day in days) days - day else days + day }, label = { Text(dayLabels[day.value - 1]) })
                }
            }
            Text("22:00–06:00 varer til neste morgen. Like klokkeslett betyr 24 timer. Telefonens lokale tidssone brukes.", style = MaterialTheme.typography.bodySmall)
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            val from = parseClock(start); val until = parseClock(end)
            if (from == null || until == null || days.isEmpty()) error = "Velg minst én dag og gyldige klokkeslett."
            else onSave(QuietPeriod(id, name.trim().ifBlank { "Stilleperiode" }, days, from, until, enabled))
        }) { Text("Lagre") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Avbryt") } })
}
