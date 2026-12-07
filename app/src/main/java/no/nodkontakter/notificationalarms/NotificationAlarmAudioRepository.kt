package no.nodkontakter.notificationalarms

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.util.UUID
import no.nodkontakter.EmergencyApplication

class NotificationAlarmAudioRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("notification_alarm_audio", Context.MODE_PRIVATE)
    private val directory = File(context.filesDir, "notification_alarm_sounds")
    private val mutex = Mutex()
    private val mutable = MutableStateFlow(NotificationAlarmAudioCodec.decodeOrDefault(runCatching { preferences.getString("settings", null) }.getOrNull()))
    val state = mutable.asStateFlow()
    fun snapshot() = mutable.value
    fun file(audio: NotificationAlarmAudio): File? = audio.fileName?.let { File(directory, it) }
    private fun persist(audio: NotificationAlarmAudio) {
        if (!preferences.edit().putString("settings", NotificationAlarmAudioCodec.encode(audio)).commit()) throw IOException("Alarm audio not saved")
        mutable.value = audio
        runCatching { prune() }
    }
    private fun prune() {
        // Keep a previous sound file while an active player may still be preparing it.
        if ((context.applicationContext as EmergencyApplication).notificationAlarms.current().active.isNotEmpty()) return
        directory.listFiles()?.filter { it.name.endsWith(".sound") && it.name != snapshot().fileName }?.forEach { it.delete() }
    }
    suspend fun pruneUnused() = withContext(Dispatchers.IO) { mutex.withLock { prune() } }
    suspend fun volume(percent: Int) = withContext(Dispatchers.IO) { mutex.withLock { persist(snapshot().copy(volumePercent = percent)) } }
    suspend fun usePhone() = withContext(Dispatchers.IO) { mutex.withLock { persist(snapshot().copy(fileName = null, title = "")) } }
    suspend fun reset() = withContext(Dispatchers.IO) { mutex.withLock { persist(NotificationAlarmAudio()) } }
    suspend fun importSound(uri: Uri) = withContext(Dispatchers.IO) {
        require(uri.scheme in setOf("content", "android.resource"))
        mutex.withLock {
            check(directory.isDirectory || directory.mkdirs())
            val target = File(directory, "${UUID.randomUUID()}.sound")
            try {
                val title = runCatching { context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } }.getOrNull().orEmpty().take(200)
                val coroutine = currentCoroutineContext()
                context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { output ->
                    AlarmAudioImport.copy(input, output) { coroutine.ensureActive() }
                } } ?: throw IOException("Audio unavailable")
                val metadata = MediaMetadataRetriever()
                try {
                    metadata.setDataSource(target.path)
                    require(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
                    require((metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0) > 0)
                } finally { runCatching { metadata.release() } }
                persist(snapshot().copy(fileName = target.name, title = title))
            } catch (failure: Exception) { target.delete(); throw failure }
        }
    }
}
