package com.chetanbisariya.hydrapulse.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.chetanbisariya.hydrapulse.domain.model.ReminderMode
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure schedule computation logic (unit-testable) + AlarmManager scheduler.
 */
object ReminderScheduleLogic {

    fun computeNextTriggerEpochMs(
        settings: ReminderSettings,
        now: LocalDateTime,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!settings.enabled) return null

        val nowEpoch = now.atZone(zoneId).toInstant().toEpochMilli()
        if (settings.snoozeUntilEpochMs > nowEpoch) {
            return settings.snoozeUntilEpochMs
        }

        val wakeTime = LocalTime.of(
            settings.wakeHour.coerceIn(0, 23),
            settings.wakeMinute.coerceIn(0, 59)
        )
        val sleepTime = LocalTime.of(
            settings.sleepHour.coerceIn(0, 23),
            settings.sleepMinute.coerceIn(0, 59)
        )

        val candidates = when (settings.mode) {
            ReminderMode.INTERVAL -> buildIntervalCandidates(
                date = now.toLocalDate(),
                wakeTime = wakeTime,
                sleepTime = sleepTime,
                intervalMinutes = settings.intervalMinutes.coerceIn(15, 240)
            )
            ReminderMode.CUSTOM_TIMES -> buildCustomCandidates(
                date = now.toLocalDate(),
                customTimes = settings.customTimes
            )
        }

        val nextToday = candidates.firstOrNull { it.isAfter(now.plusSeconds(10)) }
        val chosen = nextToday ?: when (settings.mode) {
            ReminderMode.INTERVAL -> buildIntervalCandidates(
                date = now.toLocalDate().plusDays(1),
                wakeTime = wakeTime,
                sleepTime = sleepTime,
                intervalMinutes = settings.intervalMinutes.coerceIn(15, 240)
            ).firstOrNull()
            ReminderMode.CUSTOM_TIMES -> buildCustomCandidates(
                date = now.toLocalDate().plusDays(1),
                customTimes = settings.customTimes
            ).firstOrNull()
        }

        return chosen?.atZone(zoneId)?.toInstant()?.toEpochMilli()
    }

    private fun buildIntervalCandidates(
        date: LocalDate,
        wakeTime: LocalTime,
        sleepTime: LocalTime,
        intervalMinutes: Int
    ): List<LocalDateTime> {
        val start = LocalDateTime.of(date, wakeTime)
        var end = LocalDateTime.of(date, sleepTime)
        if (!end.isAfter(start)) {
            end = end.plusDays(1)
        }
        val list = mutableListOf<LocalDateTime>()
        var cursor = start
        while (!cursor.isAfter(end)) {
            list.add(cursor)
            cursor = cursor.plusMinutes(intervalMinutes.toLong())
        }
        return list
    }

    private fun buildCustomCandidates(
        date: LocalDate,
        customTimes: List<String>
    ): List<LocalDateTime> {
        return customTimes.mapNotNull { raw ->
            val parts = raw.split(":")
            if (parts.size != 2) return@mapNotNull null
            val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return@mapNotNull null
            val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return@mapNotNull null
            LocalDateTime.of(date, LocalTime.of(h, m))
        }.sorted()
    }
}

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNext(settings: ReminderSettings): Long? {
        cancelAll()
        if (!settings.enabled) return null

        val triggerAtMs = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.now()
        ) ?: return null

        val pendingIntent = buildAlarmPendingIntent()
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        }
        return triggerAtMs
    }

    fun cancelAll() {
        alarmManager.cancel(buildAlarmPendingIntent())
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val ALARM_REQUEST_CODE = 5101
    }
}
