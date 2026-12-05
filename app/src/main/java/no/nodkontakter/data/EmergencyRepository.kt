package no.nodkontakter.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import java.io.IOException
import no.nodkontakter.domain.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val Context.store by preferencesDataStore("emergency")
data class EmergencySettings(
    val enabled: Boolean = false,
    val contacts: List<EmergencyContact> = emptyList(),
    val region: String = "NO",
    val rules: RuleConfiguration = RuleConfiguration(),
    val configurationError: Boolean = false
)

class EmergencyRepository(context: Context) {
    private var memoryRepeat = RepeatState()
    private val store = context.applicationContext.store
    private val enabled = booleanPreferencesKey("enabled")
    private val number = stringPreferencesKey("number")
    private val contacts = stringSetPreferencesKey("contacts_v2")
    private val region = stringPreferencesKey("region")
    private val ruleKey = stringPreferencesKey("rules_v1")
    private val repeatKey = stringPreferencesKey("repeat_v1")
    private val logKey = stringPreferencesKey("diagnostics")
    private val safeData = store.data.catch { cause ->
        if (cause is IOException) emit(emptyPreferences()) else throw cause
    }
    private fun decode(prefs: Preferences): EmergencySettings {
        val rule = prefs[ruleKey]?.let { runCatching { RulesCodec.decode(it) } }
        return EmergencySettings(
            enabled = (prefs[enabled] ?: false) && rule?.isFailure != true,
            contacts = ContactStorage.decode(prefs[contacts], prefs[number]),
            region = prefs[region] ?: "NO",
            rules = rule?.getOrNull() ?: RuleConfiguration(),
            configurationError = rule?.isFailure == true
        )
    }
    val settings = safeData.map(::decode)
    val logs = safeData.map { it[logKey] ?: "Ingen hendelser registrert." }
    suspend fun addContact(value: String, name: String, country: String) {
        store.edit {
            val existing = ContactStorage.decode(it[contacts], it[number])
            val chosenName = name.ifBlank { existing.firstOrNull { contact -> contact.number == value }?.name ?: "" }
            it[contacts] = ContactStorage.encode(existing.filterNot { contact -> contact.number == value } + EmergencyContact(value, chosenName))
            it[region] = country
            it.remove(number)
            it.remove(repeatKey); memoryRepeat = RepeatState()
        }
    }
    suspend fun removeContact(value: String) {
        store.edit {
            val remaining = ContactStorage.decode(it[contacts], it[number]).filterNot { contact -> contact.number == value }
            it[contacts] = ContactStorage.encode(remaining)
            it.remove(number)
            if (remaining.isEmpty()) it[enabled] = false
            val current = decode(it)
            if (current.configurationError) it[enabled] = false
            else it[ruleKey] = RulesCodec.encode(current.rules.copy(contacts = current.rules.contacts - value))
            it.remove(repeatKey); memoryRepeat = RepeatState()
        }
    }
    suspend fun setEnabled(value: Boolean) { store.edit { it[enabled] = value; it.remove(repeatKey); memoryRepeat = RepeatState() } }
    suspend fun updateRules(transform: (RuleConfiguration) -> RuleConfiguration) {
        store.edit {
            check(!decode(it).configurationError) { "Rule configuration is unreadable" }
            val configuration = transform(decode(it).rules)
            require(configuration.global.minutes in repeatIntervals)
            require(configuration.contacts.values.all { rule -> rule.minutes == null || rule.minutes in repeatIntervals })
            require(configuration.periods.size <= 128 && configuration.contacts.size <= 1000)
            require(configuration.periods.all { p -> p.days.isNotEmpty() && p.id.isNotBlank() })
            val encoded = RulesCodec.encode(configuration)
            require(RulesCodec.decode(encoded) == configuration.copy(periods = configuration.periods.sortedBy { p -> p.id }))
            it[ruleKey] = encoded
            it.remove(repeatKey); memoryRepeat = RepeatState()
        }
    }
    suspend fun editContact(oldNumber: String, value: String, name: String, rule: ContactRules? = null) {
        store.edit {
            check(!decode(it).configurationError)
            val existing = ContactStorage.decode(it[contacts], it[number])
            require(oldNumber == value || existing.none { contact -> contact.number == value })
            it[contacts] = ContactStorage.encode(existing.map { contact ->
                if (contact.number == oldNumber) EmergencyContact(value, name) else contact
            })
            val config = decode(it).rules
            val previousRule = rule ?: config.contacts[oldNumber]
            if (previousRule != null) it[ruleKey] = RulesCodec.encode(config.copy(
                contacts = if (previousRule == ContactRules()) config.contacts - oldNumber - value
                    else (config.contacts - oldNumber) + (value to previousRule)))
            it.remove(number); it.remove(repeatKey); memoryRepeat = RepeatState()
        }
    }
    suspend fun resetRules() {
        store.edit { it.remove(ruleKey); it.remove(repeatKey); memoryRepeat = RepeatState() }
    }
    suspend fun evaluate(settings: EmergencySettings, raw: String?, ordinaryAudible: Boolean, event: CallEvent): RuleDecision {
        if (settings.configurationError) return RuleDecision.DISABLED
        // Preserve the 0.3 read-only fast path when no new rules have been configured.
        if (settings.rules.usesLegacyDefaults) return when (IncomingCallRule().evaluate(
            settings.enabled, settings.contacts.map { it.number }.toSet(), raw, settings.region, ordinaryAudible)) {
                CallDecision.DISABLED -> RuleDecision.DISABLED
                CallDecision.UNKNOWN_NUMBER -> RuleDecision.UNKNOWN_NUMBER
                CallDecision.NOT_SELECTED -> RuleDecision.NOT_SELECTED
                CallDecision.NORMAL_RINGING -> RuleDecision.NORMAL_RINGING
                CallDecision.ALERT -> RuleDecision.ALERT
            }
        var decision = RuleDecision.DISABLED
        store.edit { prefs ->
            val current = decode(prefs)
            if (current.configurationError) return@edit
            val previous = if (event.boot < 0) memoryRepeat else
                prefs[repeatKey]?.let { runCatching { RulesCodec.decodeRepeat(it) }.getOrNull() } ?: RepeatState()
            val outcome = EmergencyCallRuleEngine().evaluate(current.enabled, current.contacts.map { it.number }.toSet(),
                raw, current.region, ordinaryAudible, current.rules, event,
                previous)
            decision = outcome.decision
            if (event.boot >= 0) prefs[repeatKey] = RulesCodec.encodeRepeat(outcome.repeat)
            else { memoryRepeat = outcome.repeat; prefs.remove(repeatKey) }
        }
        return decision
    }
    suspend fun pruneRepeat(elapsed: Long, boot: Int) {
        store.edit {
            val old = it[repeatKey]?.let { value -> runCatching { RulesCodec.decodeRepeat(value) }.getOrNull() }
            if (old != null && boot >= 0 && old.boot == boot) {
                fun valid(time: Long) = elapsed - time in 0..MAX_REPEAT_MS
                val clean = old.copy(first = old.first.filterValues(::valid), seen = old.seen.filterValues(::valid))
                if (clean.first.isEmpty() && clean.seen.isEmpty()) it.remove(repeatKey)
                else if (clean != old) it[repeatKey] = RulesCodec.encodeRepeat(clean)
            } else it.remove(repeatKey)
        }
    }
    // Only fixed application messages. Never pass numbers, URIs or exception messages here.
    suspend fun log(message: String) {
        val line = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm:ss")) + " · " + message
        store.edit { it[logKey] = ((it[logKey] ?: "").lines().filter(String::isNotBlank) + line).takeLast(60).joinToString("\n") }
    }
    suspend fun clearLog() { store.edit { it.remove(logKey) } }
}
