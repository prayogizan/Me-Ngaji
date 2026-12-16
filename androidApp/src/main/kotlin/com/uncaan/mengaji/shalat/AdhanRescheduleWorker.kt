package com.uncaan.mengaji.shalat

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker that refreshes rolling daily Adhan alarms every 24 hours
 * so prayer schedules stay synchronized across midnight and DST boundaries without wake locks.
 *
 * @param appContext Android application context.
 * @param params WorkManager parameters.
 */
class AdhanRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params), KoinComponent {

    private val shalatRepository: ShalatRepository by inject()

    override suspend fun doWork(): Result {
        return try {
            shalatRepository.rescheduleAllAdhanAlerts()
            Result.success()
        } catch (_: Throwable) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

/**
 * Idempotent WorkManager scheduler for [AdhanRescheduleWorker].
 */
object AdhanWorkScheduler {

    /** Unique WorkManager job name for daily Adhan alarm rescheduling. */
    const val WORK_NAME: String = "mengaji_daily_adhan_reschedule"

    /**
     * Enqueues a 24-hour periodic refresh job using [ExistingPeriodicWorkPolicy.KEEP] so
     * repeated invocations on cold start or boot never duplicate work.
     *
     * @param context Android application context.
     */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<AdhanRescheduleWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
