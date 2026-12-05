package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test

class ContactStorageTest {
    @Test fun `legacy number is retained on upgrade`() {
        assertEquals(listOf(EmergencyContact("+4741234567")), ContactStorage.decode(null, "+4741234567"))
    }
    @Test fun `deleting the last contact cannot restore the legacy number`() {
        assertTrue(ContactStorage.decode(emptySet(), "+4741234567").isEmpty())
    }
    @Test fun `multiple numbers and Norwegian names round trip`() {
        val contacts = listOf(EmergencyContact("+4741234567", "Åse: hjem"), EmergencyContact("+4791234567", "Øyvind"))
        assertEquals(contacts.toSet(), ContactStorage.decode(ContactStorage.encode(contacts), null).toSet())
    }
    @Test fun `duplicate numbers are stored once and malformed records are ignored`() {
        val contact = EmergencyContact("+4741234567", "Åse")
        val encoded = ContactStorage.encode(listOf(contact, contact))
        assertEquals(1, encoded.size)
        assertEquals(listOf(contact), ContactStorage.decode(encoded + setOf("invalid", "+4791234567:!"), null))
    }
}
