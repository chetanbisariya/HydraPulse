package com.chetanbisariya.hydrapulse.domain.model

enum class HydrationPaceStatus {
    GOAL_MET,
    AHEAD,
    ON_TRACK,
    SLIGHTLY_BEHIND,
    CATCH_UP_NEEDED,
    OUTSIDE_ACTIVE_WINDOW
}

data class HydrationPacingForecast(
    val momentumScore: Int = 100,
    val paceStatus: HydrationPaceStatus = HydrationPaceStatus.ON_TRACK,
    val expectedMlByNow: Int = 0,
    val deltaMl: Int = 0,
    val projectedEndOfDayMl: Int = 0,
    val minutesSinceLastDrink: Long? = null,
    val recommendedDoseMl: Int = 250,
    val recommendedBeverage: BeverageType = BeverageType.WATER,
    val recommendedContainerName: String = "Glass",
    val headline: String = "",
    val coachTip: String = ""
)

data class HydrationPatternInsights(
    val totalDaysTracked: Int = 0,
    val peakWindowLabel: String? = null,
    val slumpWindowLabel: String? = null,
    val weekdayGoalRatePct: Int = 0,
    val weekendGoalRatePct: Int = 0,
    val caffeineAndSodaSharePct: Int = 0,
    val insights: List<String> = emptyList()
)

data class SmartReminderRecommendation(
    val recommendedIntervalMinutes: Int = 60,
    val recommendedCustomTimes: List<String> = emptyList(),
    val estimatedRefillsPerDay: Int = 8,
    val rationale: String = ""
)

sealed interface HydraAiAction {
    data class LogDrink(
        val rawMl: Int,
        val beverageType: BeverageType,
        val containerName: String,
        val label: String
    ) : HydraAiAction

    data class ApplySmartInterval(
        val intervalMinutes: Int,
        val label: String
    ) : HydraAiAction

    data class ApplySmartCustomTimes(
        val customTimes: List<String>,
        val label: String
    ) : HydraAiAction

    data object OpenCalculator : HydraAiAction
}

data class HydraAiMessage(
    val id: Long,
    val isFromUser: Boolean,
    val text: String,
    val action: HydraAiAction? = null
)
