package com.truckie1.app.packs

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import com.truckie1.flags.FeatureFlags
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Schedules pack-update periodic work only after the app is fully loaded.
 *
 * Never call from [android.app.Application.onCreate].
 * Process-once guard avoids REPLACE churn on every Activity resume.
 */
object PackUpdateScheduleGate {
    private val scheduledThisProcess = AtomicBoolean(false)

    /** Test hook — resets the process-once guard. */
    fun resetForTests() {
        scheduledThisProcess.set(false)
    }

    fun ensureScheduledAfterAppLoad(
        context: Context,
        flags: FeatureFlags,
        store: PackUpdateScheduleStore,
        force: Boolean = false,
    ): Boolean {
        if (!PackUpdateScheduleCatalog.isEnabled(flags)) {
            PackUpdateScheduler.cancel(context)
            return false
        }
        if (!force && !scheduledThisProcess.compareAndSet(false, true)) {
            return false
        }
        if (force) {
            scheduledThisProcess.set(true)
        }
        PackUpdateScheduler.enqueue(
            context = context,
            frequency = store.frequency(),
            unmeteredOnly = store.unmeteredOnly(),
            policy = ExistingPeriodicWorkPolicy.UPDATE,
        )
        return true
    }

    /** Re-enqueue when the driver changes frequency or unmetered toggle. */
    fun rescheduleFromSettings(
        context: Context,
        flags: FeatureFlags,
        store: PackUpdateScheduleStore,
    ) {
        if (!PackUpdateScheduleCatalog.isEnabled(flags)) {
            PackUpdateScheduler.cancel(context)
            return
        }
        PackUpdateScheduler.enqueue(
            context = context,
            frequency = store.frequency(),
            unmeteredOnly = store.unmeteredOnly(),
            policy = ExistingPeriodicWorkPolicy.UPDATE,
        )
        scheduledThisProcess.set(true)
    }
}
