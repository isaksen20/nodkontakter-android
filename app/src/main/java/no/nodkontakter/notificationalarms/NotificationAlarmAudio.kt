package no.nodkontakter.notificationalarms

import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

/** Separate from phone-call audio preferences. Null file means the current phone alarm tone. */
data class NotificationAlarmAudio(val fileName: String? = null, val title: String = "", val volumePercent: Int = 100) {
    init {
        require(fileName == null || Regex("[a-f0-9-]{36}\\.sound").matches(fileName))
        require(title.length <= 200 && volumePercent in 0..100)
    }
    val gain: Float get() = volumePercent / 100f
}
object NotificationAlarmAudioCodec {
    fun encode(audio: NotificationAlarmAudio): String = JSONObject().put("schema", 1)
        .put("file", audio.fileName ?: "").put("title", audio.title).put("volume", audio.volumePercent).toString()
    fun decode(value: String): NotificationAlarmAudio {
        require(value.length <= 5000)
        val json = JSONObject(value); require(json.getInt("schema") == 1)
        val rawVolume = json.get("volume")
        require(rawVolume is Number && rawVolume.toDouble() == rawVolume.toInt().toDouble())
        return NotificationAlarmAudio(json.getString("file").ifEmpty { null }, json.getString("title"), rawVolume.toInt())
    }
    fun decodeOrDefault(value: String?): NotificationAlarmAudio = runCatching { value?.let(::decode) ?: NotificationAlarmAudio() }.getOrDefault(NotificationAlarmAudio())
}
object AlarmAudioImport {
    const val MAX_BYTES = 20_000_000
    fun copy(input: InputStream, output: OutputStream, maximum: Int = MAX_BYTES, checkActive: () -> Unit = {}) {
        require(maximum > 0)
        val buffer = ByteArray(8192); var total = 0L
        while (true) {
            checkActive()
            val count = input.read(buffer)
            if (count < 0) break
            total += count; require(total <= maximum) { "Audio file exceeds limit" }
            output.write(buffer, 0, count)
        }
        require(total > 0) { "Empty audio file" }
    }
}
