package no.nodkontakter.updates

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.concurrent.CancellationException

class ApkVerificationTest {
    private val bytes = ByteArray(90_000) { (it % 251).toByte() }
    private val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    private fun verify(value: ByteArray, size: Long = bytes.size.toLong(), sha: String = hash) =
        ApkVerification.copyAndVerify(value.inputStream(), ByteArrayOutputStream(), size, sha)
    @Test fun exactCopyIsVerifiedAcrossMultipleChunks() {
        val output = ByteArrayOutputStream(); var activeChecks = 0
        ApkVerification.copyAndVerify(bytes.inputStream(), output, bytes.size.toLong(), hash) { activeChecks++ }
        assertArrayEquals(bytes, output.toByteArray()); assertTrue(activeChecks >= 3)
    }
    @Test fun truncatedDownloadIsRejected() { assertTrue(runCatching { verify(bytes.copyOf(89_999)) }.isFailure) }
    @Test fun oversizedDownloadIsRejected() { assertTrue(runCatching { verify(bytes + 1.toByte()) }.isFailure) }
    @Test fun tamperedDownloadWithSameLengthIsRejected() {
        val changed = bytes.copyOf(); changed[40_000] = (changed[40_000] + 1).toByte()
        assertTrue(runCatching { verify(changed) }.isFailure)
    }
    @Test fun incorrectChecksumIsRejected() { assertTrue(runCatching { verify(bytes, sha = "0".repeat(64)) }.isFailure) }
    @Test fun invalidSizesAreRejectedBeforeReading() {
        listOf(0L, -1L, 200_000_001L).forEach { assertTrue(runCatching { verify(bytes, size = it) }.isFailure) }
    }
    @Test(expected = CancellationException::class) fun cancelledCopyStopsImmediately() {
        ApkVerification.copyAndVerify(bytes.inputStream(), ByteArrayOutputStream(), bytes.size.toLong(), hash) { throw CancellationException() }
    }
    @Test fun wrongPackageVersionOrSignerIsRejected() {
        val update = AppUpdate(8, "0.8", 29, "", "", "", hash, bytes.size.toLong())
        fun valid(pkg: String? = "no.nodkontakter", code: Long = 8, installed: Set<String> = setOf("original"),
                  archive: Set<String> = setOf("original")) =
            ApkVerification.identityMatches(update, "no.nodkontakter", pkg, code, installed, archive)
        assertTrue(valid())
        assertFalse(valid(pkg = "other.app")); assertFalse(valid(pkg = null)); assertFalse(valid(code = 7))
        assertFalse(valid(archive = setOf("different"))); assertFalse(valid(installed = emptySet(), archive = emptySet()))
        assertFalse(valid(archive = setOf("original", "different")))
    }
}
