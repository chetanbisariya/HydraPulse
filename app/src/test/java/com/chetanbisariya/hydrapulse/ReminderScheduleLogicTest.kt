package com.chetanbisariya.hydrapulse

import com.chetanbisariya.hydrapulse.domain.model.ReminderMode
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.reminder.ReminderScheduleLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class ReminderScheduleLogicTest {

    @Test
    fun disabledReminders_returnsNull() {
        val settings = ReminderSettings(enabled = false)
        val next = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.of(2026, 12, 19, 10, 0),
            zoneId = ZoneOffset.UTC
        )
        assertNull(next)
    }

    @Test
    fun intervalMode_picksNextSlotWithinAwakeWindow() {
        val settings = ReminderSettings(
            enabled = true,
            mode = ReminderMode.INTERVAL,
            intervalMinutes = 60,
            wakeHour = 8,
            wakeMinute = 0,
            sleepHour = 22,
            sleepMinute = 0
        )
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.of(2026, 12, 19, 10, 15),
            zoneId = ZoneOffset.UTC
        )
        val nextTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nextEpoch!!), ZoneOffset.UTC)
        assertEquals(LocalDateTime.of(2026, 12, 19, 11, 0), nextTime)
    }

    @Test
    fun afterSleepTime_rollsOverToNextMorningWakeTime() {
        val settings = ReminderSettings(
            enabled = true,
            mode = ReminderMode.INTERVAL,
            intervalMinutes = 60,
            wakeHour = 7,
            wakeMinute = 30,
            sleepHour = 21,
            sleepMinute = 30
        )
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.of(2026, 12, 19, 22, 0),
            zoneId = ZoneOffset.UTC
        )
        val nextTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nextEpoch!!), ZoneOffset.UTC)
        assertEquals(LocalDateTime.of(2026, 12, 20, 7, 30), nextTime)
    }

    @Test
    fun customTimesMode_picksNextConfiguredSlot() {
        val settings = ReminderSettings(
            enabled = true,
            mode = ReminderMode.CUSTOM_TIMES,
            customTimes = listOf("09:00", "13:30", "18:00")
        )
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.of(2026, 12, 19, 10, 0),
            zoneId = ZoneOffset.UTC
        )
        val nextTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nextEpoch!!), ZoneOffset.UTC)
        assertEquals(LocalDateTime.of(2026, 12, 19, 13, 30), nextTime)
    }

    @Test
    fun snoozeUntilFutureEpoch_takesPrecedenceOverSchedule() {
        val now = LocalDateTime.of(2026, 12, 19, 10, 0)
        val snoozeEpoch = now.plusMinutes(15).toInstant(ZoneOffset.UTC).toEpochMilli()
        val settings = ReminderSettings(
            enabled = true,
            snoozeUntilEpochMs = snoozeEpoch
        )
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = now,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(snoozeEpoch, nextEpoch)
    }

    @Test
    fun customTimesMode_afterLastSlotRollsToNextDay() {
        val settings = ReminderSettings(
            enabled = true,
            mode = ReminderMode.CUSTOM_TIMES,
            customTimes = listOf("08:15", "20:00")
        )
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = settings,
            now = LocalDateTime.of(2026, 12, 19, 21, 0),
            zoneId = ZoneOffset.UTC
        )
        val nextTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nextEpoch!!), ZoneOffset.UTC)
        assertEquals(LocalDateTime.of(2026, 12, 20, 8, 15), nextTime)
    }
}
