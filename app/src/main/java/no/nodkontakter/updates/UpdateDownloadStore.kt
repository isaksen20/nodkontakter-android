package no.nodkontakter.updates

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

class UpdateDownloadStore(context: Context) {
    private val preferences = context.getSharedPreferences("update_download", Context.MODE_PRIVATE)
    val directory = File(context.filesDir, "updates")
    private val mutable = MutableStateFlow(runCatching {
        preferences.getString("pending", null)?.let(PendingDownloadCodec::decode)
    }.getOrNull())
    val state = mutable.asStateFlow()
    fun current() = mutable.value
    fun file(record: PendingUpdateDownload): File = File(directory, record.fileName)
    @Synchronized fun save(record: PendingUpdateDownload?) {
        val edit = preferences.edit()
        if (record == null) edit.remove("pending") else edit.putString("pending", PendingDownloadCodec.encode(record))
        if (!edit.commit()) throw IOException("Update state not saved")
        mutable.value = record
    }
    @Synchronized fun change(id: Long, transform: (PendingUpdateDownload) -> PendingUpdateDownload) {
        val current = mutable.value?.takeIf { it.id == id } ?: return
        save(transform(current))
    }
}
object UpdateUiVisibility { @Volatile var resumed = false; @Volatile var installing = false }
