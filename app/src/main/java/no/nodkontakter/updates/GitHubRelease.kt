package no.nodkontakter.updates

import org.json.JSONObject
import java.net.URI

object UpdateSource {
    const val REPOSITORY = "isaksen20/nodkontakter-android"
    const val HOME = "https://github.com/$REPOSITORY"
    const val LATEST_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
}

data class ReleaseHeader(val tag: String, val manifestUrl: String, val json: String)
data class AppUpdate(
    val versionCode: Int,
    val versionName: String,
    val minSdk: Int,
    val apkName: String,
    val apkUrl: String,
    val releaseUrl: String,
    val sha256: String,
    val size: Long
) {
    fun isNewerThan(installedCode: Int) = versionCode > installedCode
}

/** Accept only production releases and assets from this project's HTTPS release path. */
object GitHubReleaseParser {
    private val versionPattern = Regex("[0-9]+\\.[0-9]+(?:\\.[0-9]+)?")
    private fun assetUrl(tag: String, file: String) = "${UpdateSource.HOME}/releases/download/$tag/$file"
    fun header(json: String): ReleaseHeader {
        val release = JSONObject(json)
        require(!release.getBoolean("draft") && !release.getBoolean("prerelease"))
        val tag = release.getString("tag_name")
        require(tag.startsWith("v") && versionPattern.matches(tag.drop(1)))
        require(release.getString("html_url") == "${UpdateSource.HOME}/releases/tag/$tag")
        val assets = release.getJSONArray("assets")
        require(assets.length() <= 100)
        val manifest = (0 until assets.length()).map { assets.getJSONObject(it) }
            .single { it.getString("name") == "update.json" }
        val url = manifest.getString("browser_download_url")
        require(url == assetUrl(tag, "update.json"))
        require(URI(url).scheme == "https")
        return ReleaseHeader(tag, url, json)
    }
    fun parse(header: ReleaseHeader, manifestJson: String): AppUpdate {
        val manifest = JSONObject(manifestJson)
        require(manifest.getInt("schemaVersion") == 1)
        val rawCode = manifest.get("versionCode")
        require(rawCode is Number && rawCode.toLong() in 1..Int.MAX_VALUE.toLong() && rawCode.toDouble() == rawCode.toLong().toDouble())
        val code = rawCode.toInt()
        val name = manifest.getString("versionName")
        require(versionPattern.matches(name) && header.tag == "v$name")
        val minSdk = manifest.getInt("minSdk").also { require(it >= 29) }
        val apk = manifest.getJSONObject("apk")
        val file = apk.getString("name").also { require(it == "nodkontakter-$name.apk") }
        val checksum = apk.getString("sha256").also { require(Regex("[a-f0-9]{64}").matches(it)) }
        val size = apk.getLong("size").also { require(it in 1..200_000_000L) }
        val release = JSONObject(header.json)
        val assets = release.getJSONArray("assets")
        val asset = (0 until assets.length()).map { assets.getJSONObject(it) }.single { it.getString("name") == file }
        val url = asset.getString("browser_download_url").also { require(it == assetUrl(header.tag, file)) }
        require(asset.getLong("size") == size)
        return AppUpdate(code, name, minSdk, file, url, release.getString("html_url"), checksum, size)
    }
}
