package no.nodkontakter.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import no.nodkontakter.domain.*
import java.io.File
import java.io.IOException
import java.util.UUID

/** Independent audio preferences; no changes to contact rules or repeat-call storage. */
class AudioSettingsRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("audio_settings", Context.MODE_PRIVATE)
    private val directory = File(context.filesDir, "ringtones")
    private val mutex = Mutex()
    private val state = MutableStateFlow(AudioSettingsCodec.decodeOrDefault(
        runCatching { preferences.getString("settings_v1", null) }.getOrNull()))
    val settings = state.asStateFlow()
    fun snapshot(): AudioSettings = state.value
    fun file(tone: ToneSelection): File? = tone.fileName?.let { File(directory, it) }
    private fun persist(settings: AudioSettings) {
        if (!preferences.edit().putString("settings_v1", AudioSettingsCodec.encode(settings)).commit()) throw IOException("Audio settings not saved")
        state.value = settings
        directory.listFiles()?.filter { it.name.endsWith(".sound") && it.name !in settings.filesInUse }?.forEach { it.delete() }
    }
    suspend fun update(transform: (AudioSettings) -> AudioSettings) = withContext(Dispatchers.IO) {
        mutex.withLock { persist(transform(state.value)) }
    }
    suspend fun selectTone(number: String?, tone: ToneSelection?) = update {
        if (number == null) it.copy(defaultTone = tone ?: ToneSelection())
        else it.copy(contactTones = if (tone == null) it.contactTones - number else it.contactTones + (number to tone))
    }
    suspend fun importTone(uri: Uri, number: String?) = withContext(Dispatchers.IO) {
        require(uri.scheme in setOf("content", "android.resource"))
        mutex.withLock {
            check(directory.exists() || directory.mkdirs())
            val target = File(directory, "${UUID.randomUUID()}.sound")
            try {
                val title = runCatching {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                }.getOrNull()?.take(200)?.ifBlank { null } ?: "Valgt ringetone"
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(8192); var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > 20_000_000) throw IOException("Audio file exceeds 20 MB")
                            output.write(buffer, 0, read)
                        }
                        if (total == 0L) throw IOException("Empty audio file")
                    }
                } ?: throw IOException("Audio file not readable")
                val metadata = MediaMetadataRetriever()
                try {
                    metadata.setDataSource(target.path)
                    require(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
                    require((metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0) > 0)
                } finally { runCatching { metadata.release() } }
                val tone = ToneSelection(target.name, title)
                val current = state.value
                persist(if (number == null) current.copy(defaultTone = tone)
                    else current.copy(contactTones = current.contactTones + (number to tone)))
            } catch (error: Exception) { target.delete(); throw error }
        }
    }
}
