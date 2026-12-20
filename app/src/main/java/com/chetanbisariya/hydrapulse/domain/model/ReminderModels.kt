package com.chetanbisariya.hydrapulse.domain.model

enum class ReminderMode {
    INTERVAL,
    CUSTOM_TIMES
}

data class ReminderSettings(
    val enabled: Boolean = true,
    val mode: ReminderMode = ReminderMode.INTERVAL,
    val intervalMinutes: Int = 60,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 30,
    val sleepHour: Int = 22,
    val sleepMinute: Int = 0,
    val customTimes: List<String> = listOf("08:00", "10:30", "13:00", "15:30", "18:00", "20:30"),
    val pauseWhenGoalMet: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val snoozeUntilEpochMs: Long = 0L
)
