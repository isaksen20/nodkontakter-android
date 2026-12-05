package no.nodkontakter.domain

import java.io.*
import java.util.Base64

/** Null file means the live phone ringtone, never silence. Missing contact override means inherit. */
data class ToneSelection(val fileName: String? = null, val name: String = "Telefonens ringetone") {
    init {
        require(fileName == null || Regex("[a-f0-9-]{36}\\.sound").matches(fileName))
        require(name.length <= 200)
    }
}
data class AudioProfile(val tone: ToneSelection = ToneSelection(), val vibration: Boolean = true, val volumePercent: Int = 100) {
    init { require(volumePercent in 0..100) }
    val usesOriginalPlayer: Boolean get() = tone.fileName == null && volumePercent == 100
    val gain: Float get() = volumePercent / 100f
}
data class AudioSettings(
    val defaultTone: ToneSelection = ToneSelection(),
    val vibration: Boolean = true,
    val volumePercent: Int = 100,
    val contactTones: Map<String, ToneSelection> = emptyMap()
) {
    init { require(volumePercent in 0..100); require(contactTones.size <= 1000) }
    fun resolve(number: String?): AudioProfile = AudioProfile(contactTones[number] ?: defaultTone, vibration, volumePercent)
    fun renameContact(old: String, new: String): AudioSettings {
        if (old == new || old !in contactTones) return this
        return copy(contactTones = (contactTones - old) + (new to contactTones.getValue(old)))
    }
    val filesInUse: Set<String> get() = (contactTones.values + defaultTone).mapNotNull { it.fileName }.toSet()
}
object AudioSettingsCodec {
    fun decodeOrDefault(value: String?): AudioSettings = value?.let {
        runCatching { decode(it) }.getOrDefault(AudioSettings())
    } ?: AudioSettings()
    fun encode(settings: AudioSettings): String {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            fun tone(value: ToneSelection) { out.writeUTF(value.fileName ?: ""); out.writeUTF(value.name) }
            out.writeInt(1); tone(settings.defaultTone)
            out.writeBoolean(settings.vibration); out.writeInt(settings.volumePercent)
            out.writeInt(settings.contactTones.size)
            settings.contactTones.toSortedMap().forEach { (number, value) -> out.writeUTF(number); tone(value) }
        }
        return Base64.getEncoder().encodeToString(buffer.toByteArray())
    }
    fun decode(value: String): AudioSettings {
        require(value.length <= 1_000_000)
        return DataInputStream(ByteArrayInputStream(Base64.getDecoder().decode(value))).use { input ->
            fun tone() = ToneSelection(input.readUTF().ifBlank { null }, input.readUTF())
            require(input.readInt() == 1)
            val default = tone(); val vibration = input.readBoolean(); val volume = input.readInt()
            val count = input.readInt().also { require(it in 0..1000) }
            val contacts = List(count) { input.readUTF() to tone() }.toMap()
            require(input.available() == 0)
            AudioSettings(default, vibration, volume, contacts)
        }
    }
}
