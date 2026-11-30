package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.CanopyDatabase
import com.example.data.local.GrowRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.QuietHoursEvaluator

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.getPreferencesOnce()

        if (!prefs.notificationsEnabled) {
            return Result.success()
        }

        val db = CanopyDatabase.getInstance(applicationContext)
        val repo = GrowRepository(applicationContext, db.growDao())

        val now = System.currentTimeMillis()
        val dueReminders = repo.getDueIncompleteReminders(now)
        val dueCuringBatches = repo.getDueCuringBatchesOnce(now)
        val dueReservoirFlushes = repo.getDueReservoirFlushesOnce(now)

        if (dueReminders.isEmpty() && dueCuringBatches.isEmpty() && dueReservoirFlushes.isEmpty()) {
            return Result.success()
        }

        // Silence notifications during configured quiet hours and defer until quiet hours end
        if (prefs.quietHoursEnabled &&
            QuietHoursEvaluator.isCurrentlyQuiet(prefs.quietStartMinutes, prefs.quietEndMinutes)
        ) {
            val delayMillis = QuietHoursEvaluator.millisUntilQuietHoursEnd(
                prefs.quietStartMinutes,
                prefs.quietEndMinutes
            )
            ReminderScheduler.scheduleDeferredCheck(applicationContext, delayMillis)
            return Result.success()
        }

        val cooldownMillis = 6 * 3_600_000L
        dueReminders.forEach { reminder ->
            val lastSent = reminder.lastNotifiedAt ?: 0L
            if (now - lastSent >= cooldownMillis) {
                val plant = repo.getPlantOnce(reminder.plantId)
                val plantLabel = plant?.let { "${it.name} (${it.strainName})" } ?: "Grow Tent"
                val title = "${reminder.type.label} Due • $plantLabel"
                val body = buildString {
                    append(reminder.title)
                    if (reminder.notes.isNotBlank()) {
                        append(" — ")
                        append(reminder.notes)
                    }
                }
                val posted = ReminderNotificationHelper.postReminderNotification(
                    context = applicationContext,
                    notificationId = reminder.id.toInt() + 1000,
                    title = title,
                    body = body,
                    plantId = reminder.plantId
                )
                if (posted) {
                    repo.markReminderNotified(reminder, now)
                }
            }
        }

        // Local push alerts for overdue curing jar burps
        dueCuringBatches.forEach { batch ->
            val rhHint = batch.currentHumidityPct?.let { "Last RH ${it.toInt()}%." } ?: ""
            ReminderNotificationHelper.postReminderNotification(
                context = applicationContext,
                notificationId = 30_000 + batch.id.toInt(),
                title = "Burp Due • ${batch.label}",
                body = "${batch.strainName.ifBlank { "Curing batch" }} is ready for fresh air exchange. $rhHint".trim()
            )
        }

        // Local push alerts for overdue reservoir clean / line flush
        dueReservoirFlushes.forEach { res ->
            ReminderNotificationHelper.postReminderNotification(
                context = applicationContext,
                notificationId = 40_000 + res.id.toInt(),
                title = "Reservoir Clean Due • ${res.label}",
                body = "${res.flushIntervalDays}-day tank clean & line flush interval reached."
            )
        }

        return Result.success()
    }
}
