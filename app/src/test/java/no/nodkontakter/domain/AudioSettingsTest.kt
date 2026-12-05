package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test

class AudioSettingsTest {
    private val number = "+4741234567"
    private val other = "+4791234567"
    private val globalTone = ToneSelection("11111111-1111-1111-1111-111111111111.sound", "Felles ringetone")
    private val ownTone = ToneSelection("22222222-2222-2222-2222-222222222222.sound", "Egen æøå-tone")
    @Test fun `no new settings preserves phone ringtone full gain and vibration`() {
        val settings = AudioSettingsCodec.decodeOrDefault(null)
        for (contact in listOf(null, number, other)) {
            val profile = settings.resolve(contact)
            assertNull(profile.tone.fileName)
            assertTrue(profile.usesOriginalPlayer)
            assertTrue(profile.vibration)
            assertEquals(1f, profile.gain, 0.0001f)
        }
    }
    @Test fun `empty global selection always follows live phone ringtone`() {
        assertEquals(ToneSelection(), AudioSettings().defaultTone)
        assertNull(AudioSettings().resolve(number).tone.fileName)
    }
    @Test fun `contacts without overrides inherit selected app ringtone`() {
        val settings = AudioSettings(defaultTone = globalTone)
        assertEquals(globalTone, settings.resolve(number).tone)
        assertEquals(globalTone, settings.resolve(null).tone)
    }
    @Test fun `individual tone takes precedence without changing other contacts`() {
        val settings = AudioSettings(defaultTone = globalTone, contactTones = mapOf(number to ownTone))
        assertEquals(ownTone, settings.resolve(number).tone)
        assertEquals(globalTone, settings.resolve(other).tone)
    }
    @Test fun `contact can explicitly choose phone ringtone despite custom global tone`() {
        val settings = AudioSettings(defaultTone = globalTone, contactTones = mapOf(number to ToneSelection()))
        assertNull(settings.resolve(number).tone.fileName)
        assertTrue(settings.resolve(number).usesOriginalPlayer)
    }
    @Test fun `clearing app tone restores phone tone for inherited contacts only`() {
        val settings = AudioSettings(defaultTone = globalTone, contactTones = mapOf(number to ownTone)).copy(defaultTone = ToneSelection())
        assertNull(settings.resolve(other).tone.fileName)
        assertEquals(ownTone, settings.resolve(number).tone)
    }
    @Test fun `clearing contact override restores inheritance`() {
        val settings = AudioSettings(defaultTone = globalTone, contactTones = mapOf(number to ownTone))
        assertEquals(globalTone, settings.copy(contactTones = settings.contactTones - number).resolve(number).tone)
    }
    @Test fun `vibration can be disabled without changing ringtone or volume`() {
        val profile = AudioSettings(vibration = false).resolve(number)
        assertFalse(profile.vibration)
        assertTrue(profile.usesOriginalPlayer)
        assertEquals(1f, profile.gain, 0.0001f)
    }
    @Test fun `volume is bounded player attenuation rather than system gain`() {
        assertEquals(0f, AudioSettings(volumePercent = 0).resolve(number).gain, 0.0001f)
        assertEquals(0.5f, AudioSettings(volumePercent = 50).resolve(number).gain, 0.0001f)
        assertEquals(1f, AudioSettings(volumePercent = 100).resolve(number).gain, 0.0001f)
        assertFalse(AudioSettings(volumePercent = 50).resolve(number).usesOriginalPlayer)
        for (value in listOf(-1, 101)) assertTrue(runCatching { AudioSettings(volumePercent = value) }.isFailure)
    }
    @Test fun `zero volume and vibration off remain explicit silence`() {
        val profile = AudioSettings(volumePercent = 0, vibration = false).resolve(number)
        assertFalse(profile.vibration); assertEquals(0f, profile.gain, 0.0001f)
    }
    @Test fun `complete settings round trip across app restart`() {
        val settings = AudioSettings(globalTone, false, 45, mapOf(number to ownTone, other to ToneSelection()))
        assertEquals(settings, AudioSettingsCodec.decode(AudioSettingsCodec.encode(settings)))
    }
    @Test fun `corrupt optional audio settings restore the working defaults`() {
        for (value in listOf("", "bad data", AudioSettingsCodec.encode(AudioSettings()).dropLast(8)))
            assertEquals(AudioSettings(), AudioSettingsCodec.decodeOrDefault(value))
    }
    @Test fun `renaming number retains its own tone`() {
        val settings = AudioSettings(contactTones = mapOf(number to ownTone)).renameContact(number, other)
        assertFalse(number in settings.contactTones)
        assertEquals(ownTone, settings.resolve(other).tone)
    }
    @Test fun `used-file set protects shared and default tones from premature deletion`() {
        val settings = AudioSettings(globalTone, contactTones = mapOf(number to ownTone, other to globalTone))
        assertEquals(setOf(globalTone.fileName, ownTone.fileName), settings.filesInUse)
        assertEquals(setOf(globalTone.fileName), settings.copy(contactTones = settings.contactTones - number).filesInUse)
    }
    @Test fun `custom file identifiers cannot access paths outside the ringtone directory`() {
        for (path in listOf("../private.sound", "/sdcard/audio.mp3", "https://example.com/tone", "bad.sound"))
            assertTrue(runCatching { ToneSelection(path) }.isFailure)
    }
}
