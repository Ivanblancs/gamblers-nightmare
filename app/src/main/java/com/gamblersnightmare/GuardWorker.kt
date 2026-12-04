package com.gamblersnightmare

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Every 15 minutes: re-apply locks and Private DNS, and freeze any newly installed gambling apps. */
class GuardWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        if (!Protection.isDeviceOwner(ctx) || !LockState(ctx).isActive) return Result.success()
        Protection.applyLocks(ctx)
        Protection.applyDns(ctx)
        AppFreezer.freezeGamblingApps(ctx)
        return Result.success()
    }

    companion object {
        private const val NAME = "guard"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<GuardWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<GuardWorker>().build())
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
        }
    }
}
