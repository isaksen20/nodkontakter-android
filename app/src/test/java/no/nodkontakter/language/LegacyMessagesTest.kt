package no.nodkontakter.language

import no.nodkontakter.R
import org.junit.Assert.*
import org.junit.Test

class LegacyMessagesTest {
    private fun translated(value: String) = LegacyMessages.translate(value) { id, args ->
        when (id) {
            R.string.message_110 -> "Version ${args[0]} is available."
            R.string.message_198 -> "Call screening: ${args[0]}"
            R.string.message_200 -> "Not selected"
            R.string.message_208 -> "One active – supported"
            R.string.message_207 -> "SIM: ${args[0]}"
            R.string.message_239 -> "Sound service started; waiting for confirmed phone status."
            R.string.message_265 -> "New version available"
            R.string.message_127 -> "Save a number and allow phone status. One active SIM is required."
            else -> "resource:$id(${args.joinToString()})"
        }
    }
    @Test fun `legacy update version is preserved as a formatting argument`() {
        assertEquals("Version 1.0 is available.", translated("Versjon 1.0 er tilgjengelig."))
    }
    @Test fun `nested diagnostic states are translated with their heading`() {
        assertEquals("Call screening: Not selected", translated("Anropsfiltrering: Ikke valgt"))
    }
    @Test fun `SIM diagnostics localize the value and remove historical prototype wording`() {
        assertEquals("SIM: One active – supported", translated("SIM: Én aktiv – støttet i prototypen"))
    }
    @Test fun `original protected call-service event text remains readable in other languages`() {
        assertEquals("Sound service started; waiting for confirmed phone status.",
            translated("Lydtjenesten er startet; venter på bekreftet telefonstatus."))
    }
    @Test fun `prototype wording is replaced at display boundary without changing stored data`() {
        val original = "Lagre et nummer, gi telefonstatus og velg anropsfiltrering. Prototypen krever én aktiv SIM."
        assertFalse(translated(original).contains("Prototyp"))
        assertTrue(translated(original).contains("One active SIM"))
        assertTrue(original.contains("Prototypen"))
    }
    @Test fun `unknown text is not rewritten`() {
        assertEquals("Mamma – 123", translated("Mamma – 123"))
    }
    @Test fun `multiple diagnostic paragraphs retain layout`() {
        val raw = "Anropsfiltrering: Ikke valgt\n\nVersjon 1.0 er tilgjengelig."
        assertEquals("Call screening: Not selected\n\nVersion 1.0 is available.", translated(raw))
    }
}
