package no.nodkontakter.updates

import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import no.nodkontakter.BuildConfig
import java.io.File
import java.io.OutputStream

/** The only files offered to the installer are verified copies in private app storage. */
class UpdateDownloadCoordinator(private val context: Context, private val store: UpdateDownloadStore) {
    private val mutex = Mutex()
    suspend fun reconcile() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val record = store.current() ?: return@withLock
            if (!UpdateFlow.eligible(record.update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT)) {
                context.getSystemService(DownloadManager::class.java).remove(record.id)
                store.file(record).delete(); store.save(null); UpdateNotifications.cancelAll(context)
                return@withLock
            }
            if (record.stage == DownloadStage.READY) {
                UpdateNotifications.ready(context, store); return@withLock
            }
            if (record.stage == DownloadStage.FAILED) return@withLock
            val temporary = File(store.directory, "${record.fileName}.part")
            try {
                val manager = context.getSystemService(DownloadManager::class.java)
                val status = manager.query(DownloadManager.Query().setFilterById(record.id)).use { cursor ->
                    check(cursor.moveToFirst()) { "Download missing" }
                    cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                }
                if (status == DownloadManager.STATUS_FAILED) error("Download failed")
                if (status != DownloadManager.STATUS_SUCCESSFUL) return@withLock
                store.change(record.id) { it.copy(stage = DownloadStage.VERIFYING) }
                check(store.directory.isDirectory || store.directory.mkdirs())
                val uri = manager.getUriForDownloadedFile(record.id) ?: error("No download URI")
                val job = currentCoroutineContext()
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    temporary.outputStream().use { output ->
                        ApkVerification.copyAndVerify(input, output, record.update.size, record.update.sha256) { job.ensureActive() }
                    }
                }
                verifyIdentity(temporary, record.update)
                if (store.current()?.id != record.id) { temporary.delete(); return@withLock }
                check(temporary.renameTo(store.file(record)))
                store.change(record.id) { it.copy(stage = DownloadStage.READY, error = null) }
                UpdateNotifications.ready(context, store)
            } catch (cancelled: CancellationException) { temporary.delete(); throw cancelled }
              catch (_: Exception) {
                temporary.delete()
                store.change(record.id) { it.copy(stage = DownloadStage.FAILED,
                    error = "Nedlastingen kunne ikke kontrolleres. Prøv å laste ned på nytt.") }
            }
        }
    }
    suspend fun verifiedFile(id: Long): File = withContext(Dispatchers.IO) {
        mutex.withLock {
            val record = store.current()?.takeIf { it.id == id && it.stage == DownloadStage.READY }
                ?: error("No verified update")
            check(UpdateFlow.eligible(record.update, BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT))
            val file = store.file(record)
            try {
                val job = currentCoroutineContext()
                file.inputStream().use { ApkVerification.copyAndVerify(it, object : OutputStream() {
                    override fun write(b: Int) {}
                    override fun write(b: ByteArray, off: Int, len: Int) {}
                }, record.update.size, record.update.sha256) { job.ensureActive() } }
                verifyIdentity(file, record.update)
                file
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (failure: Exception) {
                file.delete()
                store.change(id) { it.copy(stage = DownloadStage.FAILED,
                    error = "Oppdateringsfilen kunne ikke kontrolleres. Last den ned på nytt.") }
                UpdateNotifications.cancelReady(context)
                throw failure
            }
        }
    }
    @Suppress("DEPRECATION")
    private fun verifyIdentity(file: File, expected: AppUpdate) {
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: error("Invalid APK")
        val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        fun signers(info: PackageInfo) = info.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
        check(ApkVerification.identityMatches(expected, context.packageName, archive.packageName, archive.longVersionCode,
            signers(installed), signers(archive))) { "APK identity differs" }
        check((archive.applicationInfo?.minSdkVersion ?: Int.MAX_VALUE) <= Build.VERSION.SDK_INT)
    }
}
