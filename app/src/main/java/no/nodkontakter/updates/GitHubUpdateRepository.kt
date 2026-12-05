package no.nodkontakter.updates

import android.app.DownloadManager
import no.nodkontakter.R
import no.nodkontakter.language.*
import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

/** Independent of call screening and the audio service. */
class GitHubUpdateRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("github_updates", Context.MODE_PRIVATE)
    var automatic: Boolean
        get() = preferences.getBoolean("automatic", true)
        set(value) { preferences.edit().putBoolean("automatic", value).apply() }
    fun shouldCheck(now: Long): Boolean {
        if (!automatic) return false
        val previous = preferences.getLong("lastAttempt", 0)
        val delay = if (preferences.getBoolean("lastSucceeded", false)) 24 * 60 * 60_000L else 60 * 60_000L
        return previous == 0L || now < previous || now - previous >= delay
    }
    fun cached(): AppUpdate? = runCatching {
        val release = preferences.getString("release", null) ?: return null
        val manifest = preferences.getString("manifest", null) ?: return null
        GitHubReleaseParser.parse(GitHubReleaseParser.header(release), manifest)
    }.getOrNull()

    suspend fun fetch(): AppUpdate? = withContext(Dispatchers.IO) {
        preferences.edit().putLong("lastAttempt", System.currentTimeMillis()).putBoolean("lastSucceeded", false).apply()
        val releaseJson = get(UpdateSource.LATEST_API, allowMissing = true)
        if (releaseJson == null) {
            preferences.edit().remove("release").remove("manifest").putBoolean("lastSucceeded", true).apply()
            return@withContext null
        }
        val header = GitHubReleaseParser.header(releaseJson)
        val manifest = get(header.manifestUrl) ?: throw IOException("Missing metadata")
        val update = GitHubReleaseParser.parse(header, manifest)
        preferences.edit().putString("release", releaseJson).putString("manifest", manifest)
            .putBoolean("lastSucceeded", true).apply()
        update
    }
    private fun get(url: String, allowMissing: Boolean = false): String? {
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 10000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "Nodkontakter-Android")
        // The API endpoint is fixed; the only additional URL is a validated release asset.
        try {
            val code = connection.responseCode
            if (allowMissing && code == 404) return null
            if (code != 200) throw IOException("GitHub request failed ($code)")
            return connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (true) {
                    val read = input.read(chunk)
                    if (read < 0) break
                    if (output.size() + read > 1_000_000) throw IOException("Metadata too large")
                    output.write(chunk, 0, read)
                }
                output.toString(Charsets.UTF_8.name())
            }
        } finally { connection.disconnect() }
    }
    suspend fun download(update: AppUpdate): Long = withContext(Dispatchers.IO) {
        UpdateFlow.validate(update)
        val store = (context.applicationContext as no.nodkontakter.EmergencyApplication).updateDownloads
        val previous = store.current()
        val token = UUID.randomUUID().toString()
        val unique = token.take(8)
        val request = DownloadManager.Request(Uri.parse(update.apkUrl))
            .setTitle("${LanguagePolicy.appName(AppLanguage.systemTag())} ${update.versionName}")
            .setDescription(text(R.string.message_275))
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "nodkontakter-${update.versionName}-$unique.apk")
        val manager = context.getSystemService(DownloadManager::class.java)
        val id = manager.enqueue(request)
        try { store.save(PendingUpdateDownload(id, update, token)) }
        catch (failure: Exception) { manager.remove(id); throw failure }
        UpdateNotifications.cancelAll(context)
        previous?.let { manager.remove(it.id); store.file(it).delete() }
        UpdateScheduler.verify(context)
        id
    }
}
