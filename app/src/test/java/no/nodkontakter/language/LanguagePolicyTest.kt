package no.nodkontakter.language

import org.junit.Assert.*
import org.junit.Test

class LanguagePolicyTest {
    @Test fun `all twelve requested languages are selectable`() {
        assertEquals(setOf("nb", "en", "de", "es", "sv", "da", "fi", "is", "pt", "zh-Hans", "ja", "fr"), LanguagePolicy.supported.keys)
        LanguagePolicy.supported.keys.forEach { assertEquals(it, LanguagePolicy.resolve(it)) }
    }
    @Test fun `all Norwegian system variants default to Norwegian Bokmal`() {
        for (tag in listOf("nb", "nb-NO", "nn-NO", "no", "no-NO")) {
            assertEquals("nb", LanguagePolicy.selected(null, tag))
            assertEquals("nb", LanguagePolicy.selected("system", tag))
            assertEquals("Nødkontakter", LanguagePolicy.appName(tag))
        }
    }
    @Test fun `supported regions resolve to the available translation and unsupported languages to English`() {
        assertEquals("pt", LanguagePolicy.resolve("pt-BR"))
        assertEquals("en", LanguagePolicy.resolve("en-US"))
        assertEquals("de", LanguagePolicy.resolve("de-AT"))
        assertEquals("zh-Hans", LanguagePolicy.resolve("zh-TW"))
        for (tag in listOf("ar-SA", "uk-UA", "", "invalid")) assertEquals("en", LanguagePolicy.resolve(tag))
    }
    @Test fun `chosen interface language is independent of system-based app name`() {
        assertEquals("de", LanguagePolicy.selected("de", "nb-NO"))
        assertEquals("Nødkontakter", LanguagePolicy.appName("nb-NO"))
        assertEquals("nb", LanguagePolicy.selected("nb", "de-DE"))
        assertEquals("Emergency contacts", LanguagePolicy.appName("de-DE"))
    }
    @Test fun `first run is required only on fresh installs without a completed choice`() {
        assertTrue(LanguagePolicy.needsFirstRun(false, false))
        assertFalse(LanguagePolicy.needsFirstRun(true, false))
        assertFalse(LanguagePolicy.needsFirstRun(false, true))
        assertFalse(LanguagePolicy.needsFirstRun(true, true))
    }
    @Test fun `system following updates while explicit language remains stable`() {
        assertEquals("nb", LanguagePolicy.selected("system", "nb-NO"))
        assertEquals("ja", LanguagePolicy.selected("system", "ja-JP"))
        assertEquals("fr", LanguagePolicy.selected("fr", "nb-NO"))
        assertEquals("fr", LanguagePolicy.selected("fr", "ja-JP"))
    }
}
