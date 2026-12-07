package no.nodkontakter.notificationalarms

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.concurrent.CancellationException

class NotificationAlarmAudioTest {
    private val file = "12345678-1234-1234-1234-123456789abc.sound"
    @Test fun `upgrading without audio preferences preserves phone alarm and full gain`() {
        assertEquals(NotificationAlarmAudio(), NotificationAlarmAudioCodec.decodeOrDefault(null))
        assertNull(NotificationAlarmAudio().fileName)
        assertEquals(1f, NotificationAlarmAudio().gain, 0f)
    }
    @Test fun `selected tone title and volume survive a process restart`() {
        val audio = NotificationAlarmAudio(file, "Brann – æøå 🔥", 35)
        val restored = NotificationAlarmAudioCodec.decode(NotificationAlarmAudioCodec.encode(audio))
        assertEquals(audio, restored)
        assertEquals(0.35f, restored.gain, 0.0001f)
    }
    @Test fun `gain is bounded and zero remains deliberately silent`() {
        assertEquals(0f, NotificationAlarmAudio(volumePercent = 0).gain, 0f)
        assertEquals(1f, NotificationAlarmAudio(volumePercent = 100).gain, 0f)
        for (bad in listOf(-1, 101, Int.MAX_VALUE)) assertTrue(runCatching { NotificationAlarmAudio(volumePercent = bad) }.isFailure)
    }
    @Test fun `phone tone selection can retain chosen volume`() {
        val old = NotificationAlarmAudio(file, "Custom", 25)
        assertEquals(NotificationAlarmAudio(volumePercent = 25), old.copy(fileName = null, title = ""))
    }
    @Test fun `external paths and unbounded metadata cannot enter private file selection`() {
        for (bad in listOf("../../secret.sound", "/sdcard/alarm.mp3", "https://example.org/tone", "other.sound"))
            assertTrue(runCatching { NotificationAlarmAudio(fileName = bad) }.isFailure)
        assertTrue(runCatching { NotificationAlarmAudio(title = "x".repeat(201)) }.isFailure)
    }
    @Test fun `broken or unknown audio preferences fall back to audible defaults`() {
        val valid = NotificationAlarmAudioCodec.encode(NotificationAlarmAudio(file, "Custom", 40))
        for (bad in listOf("", "{}", valid.dropLast(4), valid.replace("\"schema\":1", "\"schema\":2")))
            assertEquals(NotificationAlarmAudio(), NotificationAlarmAudioCodec.decodeOrDefault(bad))
    }
    @Test fun `fractional and out of range stored volumes are rejected`() {
        val valid = NotificationAlarmAudioCodec.encode(NotificationAlarmAudio(volumePercent = 40))
        for (bad in listOf("-1", "101", "40.5")) assertTrue(runCatching {
            NotificationAlarmAudioCodec.decode(valid.replace("\"volume\":40", "\"volume\":$bad"))
        }.isFailure)
    }
    @Test fun `import copies exact audio bytes with a size bound`() {
        val bytes = byteArrayOf(0, 1, 2, 127, -1)
        val output = ByteArrayOutputStream()
        AlarmAudioImport.copy(bytes.inputStream(), output, maximum = bytes.size)
        assertArrayEquals(bytes, output.toByteArray())
    }
    @Test fun `empty and oversized imports do not become usable sounds`() {
        assertTrue(runCatching { AlarmAudioImport.copy(byteArrayOf().inputStream(), ByteArrayOutputStream()) }.isFailure)
        val output = ByteArrayOutputStream()
        assertTrue(runCatching { AlarmAudioImport.copy(byteArrayOf(1,2,3,4,5).inputStream(), output, maximum = 4) }.isFailure)
        assertTrue(output.size() <= 4)
    }
    @Test(expected = CancellationException::class) fun `cancelled import stops before copying more data`() {
        AlarmAudioImport.copy(byteArrayOf(1,2,3).inputStream(), ByteArrayOutputStream()) { throw CancellationException() }
    }
}
