package com.example

import android.app.Application
import com.example.ai.CanopyAiService
import com.example.data.local.CanopyDatabase
import com.example.data.local.GrowRepository
import com.example.data.local.UserPreferencesRepository
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderScheduler

class CanopyLogApp : Application() {

    val database: CanopyDatabase by lazy { CanopyDatabase.getInstance(this) }
    val repository: GrowRepository by lazy { GrowRepository(this, database.growDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val aiService: CanopyAiService by lazy { CanopyAiService() }

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.createNotificationChannel(this)
        ReminderScheduler.ensurePeriodicCheck(this)
    }
}
