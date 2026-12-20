package com.chetanbisariya.hydrapulse.di

import android.content.Context
import com.chetanbisariya.hydrapulse.data.backup.LocalBackupManager
import com.chetanbisariya.hydrapulse.data.local.HydraPulseDatabase
import com.chetanbisariya.hydrapulse.data.local.UserPreferencesRepository
import com.chetanbisariya.hydrapulse.data.repository.HydrationRepository
import com.chetanbisariya.hydrapulse.reminder.ReminderScheduler
import com.chetanbisariya.hydrapulse.sensor.LocalStepSensorReader

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: HydraPulseDatabase by lazy {
        HydraPulseDatabase.getInstance(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val hydrationRepository: HydrationRepository by lazy {
        HydrationRepository(database, preferencesRepository)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }

    val backupManager: LocalBackupManager by lazy {
        LocalBackupManager(appContext, hydrationRepository)
    }

    val stepSensorReader: LocalStepSensorReader by lazy {
        LocalStepSensorReader(appContext)
    }
}
