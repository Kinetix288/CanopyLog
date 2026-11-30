package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.UserPreferencesRepository

class JarCloseAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).getPreferencesOnce()
        if (!prefs.notificationsEnabled) return Result.success()

        val batchId = inputData.getLong(KEY_BATCH_ID, 0L)
        val jarLabel = inputData.getString(KEY_JAR_LABEL).orEmpty().ifBlank { "Curing Jar" }

        ReminderNotificationHelper.postReminderNotification(
            context = applicationContext,
            notificationId = 50_000 + batchId.toInt(),
            title = "Close Curing Jar • $jarLabel",
            body = "15-minute burp window complete. Seal $jarLabel now so buds don't over-dry overnight."
        )
        return Result.success()
    }

    companion object {
        const val KEY_BATCH_ID = "batch_id"
        const val KEY_JAR_LABEL = "jar_label"
    }
}
