package no.nodkontakter.updates

import org.json.JSONObject

enum class DownloadStage { DOWNLOADING, VERIFYING, READY, FAILED }
data class PendingUpdateDownload(
    val id: Long,
    val update: AppUpdate,
    val token: String,
    val stage: DownloadStage = DownloadStage.DOWNLOADING,
    val error: String? = null,
    val readyNotified: Boolean = false
) {
    init {
        require(id > 0)
        require(Regex("[a-f0-9-]{36}").matches(token))
        UpdateFlow.validate(update)
    }
    val fileName: String get() = "update-$id-${update.versionCode}.apk"
}
object UpdateFlow {
    fun validate(update: AppUpdate) {
        require(update.versionCode > 0 && update.minSdk >= 29)
        require(Regex("[0-9]+\\.[0-9]+(?:\\.[0-9]+)?").matches(update.versionName))
        require(update.apkName == "nodkontakter-${update.versionName}.apk")
        require(update.apkUrl == "${UpdateSource.HOME}/releases/download/v${update.versionName}/${update.apkName}")
        require(update.releaseUrl == "${UpdateSource.HOME}/releases/tag/v${update.versionName}")
        require(update.size in 1..200_000_000L && Regex("[a-f0-9]{64}").matches(update.sha256))
    }
    fun eligible(update: AppUpdate?, installedCode: Int, sdk: Int): Boolean = update != null &&
        update.versionCode > installedCode && update.minSdk <= sdk
    fun shouldNotify(update: AppUpdate?, installedCode: Int, sdk: Int, automatic: Boolean,
                     notificationsAllowed: Boolean, previouslyNotified: Int): Boolean =
        automatic && notificationsAllowed && eligible(update, installedCode, sdk) && update!!.versionCode != previouslyNotified
    fun ownsCompletion(record: PendingUpdateDownload?, broadcastId: Long): Boolean =
        record != null && record.id == broadcastId && record.stage == DownloadStage.DOWNLOADING
    fun validInstallTap(record: PendingUpdateDownload?, id: Long, token: String?): Boolean =
        record?.stage == DownloadStage.READY && record.id == id && token != null && record.token == token
}

/** A foreground download may open the installer once; pausing cancels that automatic UI action. */
class AutoInstallSession {
    private var resumed = false
    private var requested: Long? = null
    fun visibility(value: Boolean) { resumed = value; if (!value) requested = null }
    fun request(id: Long) { require(id > 0); requested = id }
    fun consume(record: PendingUpdateDownload?): Boolean {
        if (!resumed || record?.stage != DownloadStage.READY || record.id != requested) return false
        requested = null
        return true
    }
}
object PendingDownloadCodec {
    fun encode(record: PendingUpdateDownload): String {
        val u = record.update
        return JSONObject().put("schema", 1).put("id", record.id).put("token", record.token)
            .put("stage", record.stage.name).put("error", record.error ?: "").put("readyNotified", record.readyNotified)
            .put("update", JSONObject().put("code", u.versionCode).put("name", u.versionName).put("minSdk", u.minSdk)
                .put("apk", u.apkName).put("url", u.apkUrl).put("release", u.releaseUrl).put("sha256", u.sha256).put("size", u.size)).toString()
    }
    fun decode(value: String): PendingUpdateDownload {
        require(value.length <= 20_000)
        val json = JSONObject(value); require(json.getInt("schema") == 1)
        val u = json.getJSONObject("update")
        return PendingUpdateDownload(json.getLong("id"), AppUpdate(u.getInt("code"), u.getString("name"), u.getInt("minSdk"),
            u.getString("apk"), u.getString("url"), u.getString("release"), u.getString("sha256"), u.getLong("size")),
            json.getString("token"), DownloadStage.valueOf(json.getString("stage")), json.optString("error").ifEmpty { null },
            json.optBoolean("readyNotified"))
    }
}
