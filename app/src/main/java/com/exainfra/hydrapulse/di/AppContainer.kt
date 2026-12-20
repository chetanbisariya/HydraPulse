package com.exainfra.hydrapulse.di

import android.content.Context
import com.exainfra.hydrapulse.data.backup.LocalBackupManager
import com.exainfra.hydrapulse.data.local.HydraPulseDatabase
import com.exainfra.hydrapulse.data.local.UserPreferencesRepository
import com.exainfra.hydrapulse.data.repository.HydrationRepository
import com.exainfra.hydrapulse.reminder.ReminderScheduler
import com.exainfra.hydrapulse.sensor.LocalStepSensorReader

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
