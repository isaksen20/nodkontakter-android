package no.nodkontakter.updates

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import kotlinx.coroutines.CancellationException
import no.nodkontakter.EmergencyApplication
import java.util.concurrent.TimeUnit

object UpdateScheduler {
    private const val CHECK = "github-update-check"
    fun sync(context: Context) {
        val manager = WorkManager.getInstance(context)
        if (GitHubUpdateRepository(context).automatic) {
            manager.enqueueUniquePeriodicWork(CHECK, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true).build()).build())
        } else {
            manager.cancelUniqueWork(CHECK)
            UpdateNotifications.cancelAvailable(context)
        }
    }
    fun verify(context: Context) = WorkManager.getInstance(context).enqueueUniqueWork(
        "verify-update-download", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<VerifyUpdateDownloadWorker>().build())
}
class UpdateCheckWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        return try {
            val repo = GitHubUpdateRepository(applicationContext)
            if (!repo.automatic) return Result.success()
            val latest = if (repo.shouldCheck(System.currentTimeMillis())) repo.fetch() else repo.cached()
            UpdateNotifications.available(applicationContext, latest, repo.automatic)
            (applicationContext as EmergencyApplication).updateCoordinator.reconcile()
            Result.success()
        } catch (cancelled: CancellationException) { throw cancelled }
          catch (_: Exception) { Result.failure() } // Next periodic run retries; no tight network loop.
    }
}
class VerifyUpdateDownloadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        val app = applicationContext as EmergencyApplication
        app.updateCoordinator.reconcile()
        if (app.updateDownloads.current()?.stage in setOf(DownloadStage.DOWNLOADING, DownloadStage.VERIFYING) && runAttemptCount < 5)
            Result.retry() else Result.success()
    } catch (cancelled: CancellationException) { throw cancelled }
      catch (_: Exception) { Result.failure() }
}
class DownloadCompletionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val app = context.applicationContext as EmergencyApplication
        // Exported for DownloadManager, but an unrelated/spoofed ID never selects a file or opens UI.
        if (UpdateFlow.ownsCompletion(app.updateDownloads.current(), intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1))) {
            UpdateScheduler.verify(context)
        }
    }
}
class UpdateSetupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) UpdateScheduler.sync(context)
    }
}
