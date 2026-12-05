package no.nodkontakter.domain

import java.util.Base64

data class EmergencyContact(val number: String, val name: String = "")

/** Explicit empty lists must not resurrect the single number saved by version 0.1. */
object ContactStorage {
    fun decode(records: Set<String>?, legacyNumber: String?): List<EmergencyContact> {
        if (records == null) return legacyNumber?.takeIf(String::isNotBlank)
            ?.let { listOf(EmergencyContact(it)) } ?: emptyList()
        return records.mapNotNull { record ->
            runCatching {
                val parts = record.split(':', limit = 2)
                require(parts.size == 2 && parts[0].startsWith('+') && parts[0].drop(1).all(Char::isDigit))
                EmergencyContact(parts[0], String(Base64.getDecoder().decode(parts[1]), Charsets.UTF_8))
            }.getOrNull()
        }.distinctBy { it.number }.sortedBy { it.name.ifBlank { it.number }.lowercase() }
    }
    fun encode(contacts: List<EmergencyContact>): Set<String> = contacts.distinctBy { it.number }.map {
        it.number + ":" + Base64.getEncoder().encodeToString(it.name.toByteArray(Charsets.UTF_8))
    }.toSet()
}
