package com.example.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val PERIODIC_WORK_NAME = "canopylog_periodic_reminders"
    private const val DEFERRED_WORK_NAME = "canopylog_deferred_quiet_reminders"
    private const val IMMEDIATE_WORK_NAME = "canopylog_immediate_reminder_check"

    fun ensurePeriodicCheck(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleDeferredCheck(context: Context, delayMillis: Long) {
        val safeDelay = delayMillis.coerceAtLeast(60_000L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DEFERRED_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleJarCloseAlert(
        context: Context,
        batchId: Long,
        jarLabel: String,
        delayMinutes: Long = 15L
    ) {
        val data = Data.Builder()
            .putLong(JarCloseAlertWorker.KEY_BATCH_ID, batchId)
            .putString(JarCloseAlertWorker.KEY_JAR_LABEL, jarLabel)
            .build()
        val request = OneTimeWorkRequestBuilder<JarCloseAlertWorker>()
            .setInputData(data)
            .setInitialDelay(delayMinutes.coerceAtLeast(1L), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "canopylog_jar_close_$batchId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelJarCloseAlert(context: Context, batchId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("canopylog_jar_close_$batchId")
    }
}
