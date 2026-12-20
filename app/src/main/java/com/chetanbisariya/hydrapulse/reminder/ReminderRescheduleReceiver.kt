package com.chetanbisariya.hydrapulse.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        val app = context.applicationContext as HydraPulseApplication
        val repo = app.container.hydrationRepository
        val scheduler = app.container.reminderScheduler

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = repo.getReminderSettings()
                if (settings.enabled) {
                    scheduler.scheduleNext(settings)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
