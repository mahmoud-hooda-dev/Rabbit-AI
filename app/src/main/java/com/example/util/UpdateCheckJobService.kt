package com.example.util

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight zero-dependency periodic background update checker using Android [JobScheduler].
 * Polls the GitHub Releases API when connected and sends a system notification once per new APK release.
 */
class UpdateCheckJobService : JobService() {

    private var checkJob: Job? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val appContext = applicationContext
        checkJob?.cancel()
        checkJob = serviceScope.launch {
            var shouldRetry = false
            try {
                val repo = OneOsGitHubUpdater.getEffectiveRepo(appContext)
                val installed = OneOsGitHubUpdater.installedVersionName()
                val installedCode = OneOsGitHubUpdater.installedVersionCode()
                val userBucket = OneOsGitHubUpdater.getOrCreateUserBucket(appContext)
                val result = OneOsGitHubUpdater.checkLatestRelease(
                    repo = repo,
                    currentVersion = installed,
                    currentVersionCode = installedCode
                )
                OneOsGitHubUpdater.markCheckCompletedNow(appContext)
                val release = result.getOrNull()
                if (release != null &&
                    release.isNewer &&
                    release.isEligibleForBucket(userBucket) &&
                    !release.apkDownloadUrl.isNullOrBlank() &&
                    !OneOsGitHubUpdater.hasNotifiedVersion(appContext, release.updateKey)
                ) {
                    val sent = UpdateNotificationHelper.showUpdateNotification(
                        context = appContext,
                        version = OneOsGitHubUpdater.formatDisplayVersion(release.normalizedVersion),
                        title = "Rabbit AI Update Available",
                        releaseNotes = release.changelog
                    )
                    if (sent) {
                        OneOsGitHubUpdater.markNotifiedVersion(appContext, release.updateKey)
                    }
                } else if (result.isFailure) {
                    shouldRetry = true
                    Log.w(TAG, "Background update check failed: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                shouldRetry = true
                Log.w(TAG, "Background update check error: ${e.message}")
            } finally {
                jobFinished(params, shouldRetry)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        checkJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "UpdateCheckJobService"
        private const val JOB_ID = 7419
        private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L // 15 min (Android JobScheduler minimum)

        fun schedulePeriodicChecks(context: Context) {
            try {
                val appContext = context.applicationContext
                val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                    ?: return
                val alreadyScheduled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    scheduler.getPendingJob(JOB_ID) != null
                } else {
                    scheduler.allPendingJobs.any { it.id == JOB_ID }
                }
                if (alreadyScheduled) return

                val component = ComponentName(appContext, UpdateCheckJobService::class.java)
                val jobInfo = JobInfo.Builder(JOB_ID, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(PERIODIC_INTERVAL_MS)
                    .setPersisted(false)
                    .build()
                scheduler.schedule(jobInfo)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to schedule periodic update checks: ${e.message}")
            }
        }
    }
}
