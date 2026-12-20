package com.chetanbisariya.hydrapulse.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.widget.HydrationGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QuickLogActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as HydraPulseApplication
        val repo = app.container.hydrationRepository
        val scheduler = app.container.reminderScheduler

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_LOG_WATER -> {
                        val amount = intent.getIntExtra(EXTRA_AMOUNT_ML, 250)
                        repo.logDrink(
                            rawMl = amount,
                            beverageType = BeverageType.WATER,
                            containerName = "${amount} mL"
                        )
                        NotificationHelper.dismissReminder(context)
                        HydrationGlanceWidget().updateAll(context)
                    }
                    ACTION_SNOOZE_15M -> {
                        val snoozeUntil = System.currentTimeMillis() + 15L * 60L * 1000L
                        repo.setSnoozeUntil(snoozeUntil)
                        val updated = repo.getReminderSettings().copy(snoozeUntilEpochMs = snoozeUntil)
                        scheduler.scheduleNext(updated)
                        NotificationHelper.dismissReminder(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOG_WATER = "com.chetanbisariya.hydrapulse.ACTION_LOG_WATER"
        const val ACTION_SNOOZE_15M = "com.chetanbisariya.hydrapulse.ACTION_SNOOZE_15M"
        const val EXTRA_AMOUNT_ML = "extra_amount_ml"
    }
}
