package no.nodkontakter.updates

import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

object ApkVerification {
    fun copyAndVerify(input: InputStream, output: OutputStream, size: Long, sha256: String,
                      checkActive: () -> Unit = {}) {
        require(size in 1..200_000_000L)
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32768); var count = 0L
        while (true) {
            checkActive()
            val read = input.read(buffer)
            if (read < 0) break
            count += read
            require(count <= size) { "APK size differs" }
            digest.update(buffer, 0, read); output.write(buffer, 0, read)
        }
        require(count == size) { "APK incomplete" }
        require(digest.digest().joinToString("") { "%02x".format(it) } == sha256) { "APK checksum differs" }
    }
    fun identityMatches(expected: AppUpdate, packageName: String, archivePackage: String?, archiveCode: Long,
                        installedSigners: Set<String>, archiveSigners: Set<String>): Boolean =
        archivePackage == packageName && archiveCode == expected.versionCode.toLong() &&
            installedSigners.isNotEmpty() && installedSigners == archiveSigners
}
