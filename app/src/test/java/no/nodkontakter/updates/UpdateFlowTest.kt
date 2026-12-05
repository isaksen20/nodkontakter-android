package no.nodkontakter.updates

import org.junit.Assert.*
import org.junit.Test

class UpdateFlowTest {
    private val update = AppUpdate(8, "0.8", 29, "nodkontakter-0.8.apk",
        "${UpdateSource.HOME}/releases/download/v0.8/nodkontakter-0.8.apk",
        "${UpdateSource.HOME}/releases/tag/v0.8", "a".repeat(64), 1234)
    private val record = PendingUpdateDownload(42, update, "12345678-1234-1234-1234-123456789abc")
    @Test fun notifyOncePerCompatibleReleaseOnlyWhenEnabledAndAllowed() {
        assertTrue(UpdateFlow.shouldNotify(update, 7, 36, true, true, 0))
        assertFalse(UpdateFlow.shouldNotify(update, 7, 36, true, true, 8))
        assertFalse(UpdateFlow.shouldNotify(update, 8, 36, true, true, 0))
        assertFalse(UpdateFlow.shouldNotify(update, 7, 28, true, true, 0))
        assertFalse(UpdateFlow.shouldNotify(update, 7, 36, false, true, 0))
        assertFalse(UpdateFlow.shouldNotify(update, 7, 36, true, false, 0))
        assertFalse(UpdateFlow.shouldNotify(null, 7, 36, true, true, 0))
    }
    @Test fun completionBroadcastMustBelongToActiveDownload() {
        assertTrue(UpdateFlow.ownsCompletion(record, 42))
        assertFalse(UpdateFlow.ownsCompletion(record, 43))
        assertFalse(UpdateFlow.ownsCompletion(null, 42))
        assertFalse(UpdateFlow.ownsCompletion(record.copy(stage = DownloadStage.VERIFYING), 42))
    }
    @Test fun installNotificationNeedsMatchingIdTokenAndVerifiedFile() {
        val ready = record.copy(stage = DownloadStage.READY)
        assertTrue(UpdateFlow.validInstallTap(ready, 42, record.token))
        assertFalse(UpdateFlow.validInstallTap(record, 42, record.token))
        assertFalse(UpdateFlow.validInstallTap(ready, 43, record.token))
        assertFalse(UpdateFlow.validInstallTap(ready, 42, "untrusted"))
        assertFalse(UpdateFlow.validInstallTap(ready, 42, null))
    }
    @Test fun foregroundDownloadOpensInstallerOnceAfterVerification() {
        val session = AutoInstallSession()
        session.visibility(true); session.request(42)
        assertFalse(session.consume(record))
        assertFalse(session.consume(record.copy(stage = DownloadStage.VERIFYING)))
        assertTrue(session.consume(record.copy(stage = DownloadStage.READY)))
        assertFalse(session.consume(record.copy(stage = DownloadStage.READY)))
    }
    @Test fun leavingAppCancelsAutomaticInstallerEvenAfterReturning() {
        val session = AutoInstallSession()
        session.visibility(true); session.request(42); session.visibility(false)
        assertFalse(session.consume(record.copy(stage = DownloadStage.READY)))
        session.visibility(true)
        assertFalse(session.consume(record.copy(stage = DownloadStage.READY)))
        session.request(42) // explicit ready-notification tap
        assertTrue(session.consume(record.copy(stage = DownloadStage.READY)))
    }
    @Test fun notificationBeforeResumeIsConsumedAfterResume() {
        val session = AutoInstallSession()
        session.request(42)
        assertFalse(session.consume(record.copy(stage = DownloadStage.READY)))
        session.visibility(true)
        assertTrue(session.consume(record.copy(stage = DownloadStage.READY)))
    }
    @Test fun wrongDownloadDoesNotConsumeExplicitRequest() {
        val session = AutoInstallSession()
        session.visibility(true); session.request(42)
        assertFalse(session.consume(record.copy(id = 43, stage = DownloadStage.READY)))
        assertTrue(session.consume(record.copy(stage = DownloadStage.READY)))
    }
    @Test fun allDownloadStatesSurviveProcessRestart() {
        DownloadStage.entries.forEach { stage ->
            val value = record.copy(stage = stage, error = "Feil", readyNotified = true)
            assertEquals(value, PendingDownloadCodec.decode(PendingDownloadCodec.encode(value)))
        }
    }
    @Test fun corruptOrExternalStoredDownloadIsRejected() {
        val encoded = PendingDownloadCodec.encode(record)
        listOf(encoded.replace("github.com", "other.example"), encoded.replace("\"schema\":1", "\"schema\":2"),
            encoded.replace("\"id\":42", "\"id\":-1"), encoded.replace("DOWNLOADING", "UNKNOWN"), "{}").forEach {
            assertTrue(runCatching { PendingDownloadCodec.decode(it) }.isFailure)
        }
    }
}
