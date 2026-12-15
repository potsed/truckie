package com.truckie1.app.packs

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Enqueues the one unique periodic pack-update check job (ATNA-187).
 *
 * Call only after the app is fully loaded — never from [android.app.Application.onCreate].
 */
object PackUpdateScheduler {
    const val UNIQUE_WORK_NAME: String = "pack-update-check"

    data class RequestSpec(
        val repeatIntervalDays: Long,
        val flexIntervalDays: Long,
        val networkType: NetworkType,
        val requiresBatteryNotLow: Boolean = true,
    )

    fun constraints(unmeteredOnly: Boolean): Constraints = Constraints
        .Builder()
        .setRequiredNetworkType(
            if (unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
        ).setRequiresBatteryNotLow(true)
        .build()

    fun requestSpec(
        frequency: PackUpdateFrequency,
        unmeteredOnly: Boolean,
    ): RequestSpec = RequestSpec(
        repeatIntervalDays = PackUpdateScheduleIntervals.repeatIntervalDays(frequency),
        flexIntervalDays = PackUpdateScheduleIntervals.flexIntervalDays(frequency),
        networkType =
        if (unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
        requiresBatteryNotLow = true,
    )

    fun enqueue(
        context: Context,
        frequency: PackUpdateFrequency,
        unmeteredOnly: Boolean,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE,
    ) {
        val spec = requestSpec(frequency, unmeteredOnly)
        val builder =
            if (spec.flexIntervalDays > 0L) {
                PeriodicWorkRequestBuilder<PackUpdateCheckWorker>(
                    spec.repeatIntervalDays,
                    TimeUnit.DAYS,
                    spec.flexIntervalDays,
                    TimeUnit.DAYS,
                )
            } else {
                PeriodicWorkRequestBuilder<PackUpdateCheckWorker>(
                    spec.repeatIntervalDays,
                    TimeUnit.DAYS,
                )
            }
        val request =
            builder
                .setConstraints(constraints(unmeteredOnly))
                .addTag(UNIQUE_WORK_NAME)
                .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            policy,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
