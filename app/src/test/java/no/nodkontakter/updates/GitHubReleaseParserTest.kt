package no.nodkontakter.updates

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GitHubReleaseParserTest {
    private fun release(version: String = "0.6"): JSONObject = JSONObject()
        .put("draft", false).put("prerelease", false).put("tag_name", "v$version")
        .put("html_url", "${UpdateSource.HOME}/releases/tag/v$version")
        .put("assets", JSONArray().put(asset("update.json", version, 250)).put(asset("nodkontakter-$version.apk", version, 12345)))
    private fun asset(name: String, version: String, size: Long) = JSONObject().put("name", name)
        .put("browser_download_url", "${UpdateSource.HOME}/releases/download/v$version/$name").put("size", size)
    private fun manifest(code: Int = 6, version: String = "0.6") = JSONObject().put("schemaVersion", 1)
        .put("versionCode", code).put("versionName", version).put("minSdk", 29)
        .put("apk", JSONObject().put("name", "nodkontakter-$version.apk").put("sha256", "a".repeat(64)).put("size", 12345))
    private fun parse(release: JSONObject = release(), manifest: JSONObject = manifest()) =
        GitHubReleaseParser.parse(GitHubReleaseParser.header(release.toString()), manifest.toString())
    @Test fun `valid newer official release is downloadable`() {
        val update = parse()
        assertTrue(update.isNewerThan(5))
        assertEquals("${UpdateSource.HOME}/releases/download/v0.6/nodkontakter-0.6.apk", update.apkUrl)
    }
    @Test fun `same version and downgrades never request an update`() {
        assertFalse(parse().isNewerThan(6)); assertFalse(parse().isNewerThan(7))
    }
    @Test fun `version code handles 0 dot 10 without floating point comparison`() {
        assertTrue(parse(release("0.10"), manifest(10, "0.10")).isNewerThan(9))
    }
    @Test fun `prerelease and draft are ignored`() {
        for (field in listOf("draft", "prerelease")) assertTrue(runCatching { parse(release().put(field, true)) }.isFailure)
    }
    @Test fun `metadata from another repository or unencrypted host is rejected`() {
        for (url in listOf("https://evil.example/update.json", "http://github.com/update.json", "${UpdateSource.HOME}/../other/update.json")) {
            val release = release()
            release.getJSONArray("assets").getJSONObject(0).put("browser_download_url", url)
            assertTrue(runCatching { parse(release) }.isFailure)
        }
    }
    @Test fun `APK redirects supplied as arbitrary metadata URL are rejected`() {
        val release = release()
        release.getJSONArray("assets").getJSONObject(1).put("browser_download_url", "https://evil.example/app.apk")
        assertTrue(runCatching { parse(release) }.isFailure)
    }
    @Test fun `a missing or duplicate APK is rejected`() {
        val missing = release().put("assets", JSONArray().put(asset("update.json", "0.6", 250)))
        assertTrue(runCatching { parse(missing) }.isFailure)
        val duplicate = release()
        duplicate.getJSONArray("assets").put(asset("nodkontakter-0.6.apk", "0.6", 12345))
        assertTrue(runCatching { parse(duplicate) }.isFailure)
    }
    @Test fun `release tag must match the signed package metadata version`() {
        assertTrue(runCatching { parse(manifest = manifest(7, "0.7")) }.isFailure)
    }
    @Test fun `asset size checksum and file name are validated`() {
        for ((key, value) in listOf("size" to 999, "size" to -1, "size" to 300_000_000, "sha256" to "invalid", "name" to "../app.apk")) {
            val manifest = manifest(); manifest.getJSONObject("apk").put(key, value)
            assertTrue(runCatching { parse(manifest = manifest) }.isFailure)
        }
    }
    @Test fun `unsupported schema and invalid version code fail closed`() {
        assertTrue(runCatching { parse(manifest = manifest().put("schemaVersion", 2)) }.isFailure)
        for (code in listOf(0, -1, "6", 6.5, 4294967302L)) {
            assertTrue(runCatching { parse(manifest = manifest().put("versionCode", code)) }.isFailure)
        }
    }
    @Test fun `future minimum Android version is retained for the UI to block downloading`() {
        assertEquals(40, parse(manifest = manifest().put("minSdk", 40)).minSdk)
    }
    @Test fun `malformed JSON never reports an update`() {
        assertTrue(runCatching { GitHubReleaseParser.header("not JSON") }.isFailure)
        assertTrue(runCatching { GitHubReleaseParser.parse(GitHubReleaseParser.header(release().toString()), "{}") }.isFailure)
    }
}
