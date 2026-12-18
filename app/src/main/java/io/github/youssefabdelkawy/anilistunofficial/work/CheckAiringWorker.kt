package io.github.youssefabdelkawy.anilistunofficial.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.youssefabdelkawy.anilistunofficial.data.NewEpisodeChecker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Checks AniList for new episodes every hour, only when there's internet. WorkManager keeps the
 * schedule across app restarts and reboots.
 */
@HiltWorker
class CheckAiringWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val checker: NewEpisodeChecker
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        checker.check()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Network or AniList errors: try again soon, a few times, then wait for the next hourly run.
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

    companion object {
        private const val WORK_NAME = "check_airing"
        private const val MAX_RETRIES = 3

        /** Starts the hourly check, or keeps the one already scheduled. */
        fun schedule(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<CheckAiringWorker>(1, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
