package com.chetanbisariya.hydrapulse.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as HydraPulseApplication
        val repo = app.container.hydrationRepository
        val scheduler = app.container.reminderScheduler

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = repo.getReminderSettings()
                if (settings.enabled) {
                    val profile = repo.getProfile()
                    val achieved = repo.getTodayEffectiveTotal()
                    val target = repo.getTodayTargetMl()

                    if (settings.snoozeUntilEpochMs > 0L) {
                        repo.setSnoozeUntil(0L)
                    }

                    val shouldSuppress = settings.pauseWhenGoalMet && achieved >= target
                    if (!shouldSuppress) {
                        NotificationHelper.showHydrationReminder(
                            context = context,
                            achievedMl = achieved,
                            targetMl = target,
                            unitSystem = profile.unitSystem,
                            settings = settings
                        )
                    }

                    scheduler.scheduleNext(settings.copy(snoozeUntilEpochMs = 0L))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
