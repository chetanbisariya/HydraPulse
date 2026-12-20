package com.chetanbisariya.hydrapulse.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chetanbisariya.hydrapulse.MainActivity
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem

object NotificationHelper {

    const val CHANNEL_ID = "hydration_reminders"
    const val NOTIFICATION_ID = 4101

    fun ensureChannel(context: Context, settings: ReminderSettings) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(settings.vibrationEnabled)
            if (settings.soundEnabled) {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    audioAttributes
                )
            } else {
                setSound(null, null)
            }
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showHydrationReminder(
        context: Context,
        achievedMl: Int,
        targetMl: Int,
        unitSystem: UnitSystem,
        settings: ReminderSettings,
        isTest: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context, settings)

        val percent = if (targetMl > 0) ((achievedMl * 100) / targetMl).coerceIn(0, 150) else 0
        val achievedLabel = HydrationCalculator.formatVolume(achievedMl, unitSystem)
        val targetLabel = HydrationCalculator.formatVolume(targetMl, unitSystem)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val add250Pending = buildQuickActionPendingIntent(
            context = context,
            action = QuickLogActionReceiver.ACTION_LOG_WATER,
            amountMl = 250,
            requestCode = 201
        )
        val add500Pending = buildQuickActionPendingIntent(
            context = context,
            action = QuickLogActionReceiver.ACTION_LOG_WATER,
            amountMl = 500,
            requestCode = 202
        )
        val snoozePending = buildQuickActionPendingIntent(
            context = context,
            action = QuickLogActionReceiver.ACTION_SNOOZE_15M,
            amountMl = 0,
            requestCode = 203
        )

        val title = if (isTest) {
            context.getString(R.string.notification_test_title)
        } else {
            context.getString(R.string.notification_title)
        }
        val body = context.getString(
            R.string.notification_body_progress,
            achievedLabel,
            targetLabel,
            percent
        )

        val add250Label = "+${HydrationCalculator.formatVolume(250, unitSystem)}"
        val add500Label = "+${HydrationCalculator.formatVolume(500, unitSystem)}"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .addAction(0, add250Label, add250Pending)
            .addAction(0, add500Label, add500Pending)
            .addAction(0, context.getString(R.string.action_snooze_15m), snoozePending)

        if (!settings.soundEnabled) {
            builder.setSilent(true)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        return true
    }

    fun dismissReminder(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun buildQuickActionPendingIntent(
        context: Context,
        action: String,
        amountMl: Int,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, QuickLogActionReceiver::class.java).apply {
            this.action = action
            putExtra(QuickLogActionReceiver.EXTRA_AMOUNT_ML, amountMl)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
