package com.chetanbisariya.hydrapulse

import com.chetanbisariya.hydrapulse.data.local.CustomContainerEntity
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.domain.ai.HydrationCoachEngine
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.ClimateZone
import com.chetanbisariya.hydrapulse.domain.model.HydraAiAction
import com.chetanbisariya.hydrapulse.domain.model.HydrationPaceStatus
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HydrationCoachEngineTest {

    private val defaultContainers = listOf(
        CustomContainerEntity(id = 1, name = "Sip", volumeMl = 100, iconKey = "sip", isDefault = true, sortOrder = 0),
        CustomContainerEntity(id = 2, name = "Glass", volumeMl = 250, iconKey = "glass", isDefault = true, sortOrder = 1),
        CustomContainerEntity(id = 3, name = "Bottle", volumeMl = 500, iconKey = "bottle", isDefault = true, sortOrder = 2)
    )

    @Test
    fun pacingForecast_detectsCatchUpAndSuggestsElectrolyteForWorkoutHeat() {
        val profile = UserHydrationProfile(
            dailyExerciseMinutes = 60,
            climateZone = ClimateZone.HOT_HUMID
        )
        val settings = ReminderSettings(wakeHour = 7, wakeMinute = 0, sleepHour = 22, sleepMinute = 0)
        // Midday at 15:00 => ~53% of 15h window -> expected ~1600 mL of 3000 mL, achieved 500 mL
        val now = LocalDateTime.of(2026, 12, 20, 15, 0)
        val forecast = HydrationCoachEngine.buildPacingForecast(
            profile = profile,
            targetMl = 3000,
            todayEffectiveMl = 500,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = settings,
            now = now
        )

        assertEquals(HydrationPaceStatus.CATCH_UP_NEEDED, forecast.paceStatus)
        assertEquals(BeverageType.ELECTROLYTE, forecast.recommendedBeverage)
        assertTrue(forecast.momentumScore < 75)
        assertTrue(forecast.deltaMl < -500)
    }

    @Test
    fun pacingForecast_reportsGoalMetWithFullMomentum() {
        val forecast = HydrationCoachEngine.buildPacingForecast(
            profile = UserHydrationProfile(),
            targetMl = 2500,
            todayEffectiveMl = 2600,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = ReminderSettings(),
            now = LocalDateTime.of(2026, 12, 20, 18, 0)
        )

        assertEquals(HydrationPaceStatus.GOAL_MET, forecast.paceStatus)
        assertEquals(100, forecast.momentumScore)
    }

    @Test
    fun naturalDrinkParser_parsesMetricImperialAndContainerNames() {
        val metric = HydrationCoachEngine.parseNaturalDrinkCommand(
            normalizedQuery = "log 300 ml herbal tea",
            containers = defaultContainers,
            unitSystem = UnitSystem.METRIC
        )
        assertNotNull(metric)
        assertEquals(300, metric!!.first)
        assertEquals(BeverageType.HERBAL_TEA, metric.second)

        val imperial = HydrationCoachEngine.parseNaturalDrinkCommand(
            normalizedQuery = "drank 10 oz coffee",
            containers = defaultContainers,
            unitSystem = UnitSystem.IMPERIAL
        )
        assertNotNull(imperial)
        assertEquals(296, imperial!!.first)
        assertEquals(BeverageType.COFFEE, imperial.second)

        val byContainer = HydrationCoachEngine.parseNaturalDrinkCommand(
            normalizedQuery = "add a bottle of water",
            containers = defaultContainers,
            unitSystem = UnitSystem.METRIC
        )
        assertNotNull(byContainer)
        assertEquals(500, byContainer!!.first)
        assertEquals(BeverageType.WATER, byContainer.second)
        assertEquals("Bottle", byContainer.third)

        val conversationalWithVolume = HydrationCoachEngine.parseNaturalDrinkCommand(
            normalizedQuery = "had 250 ml coffee",
            containers = defaultContainers,
            unitSystem = UnitSystem.METRIC
        )
        assertNotNull(conversationalWithVolume)
        assertEquals(250, conversationalWithVolume!!.first)
        assertEquals(BeverageType.COFFEE, conversationalWithVolume.second)

        // Conversational queries without volume/container must fall through to coaching advice
        assertNull(
            HydrationCoachEngine.parseNaturalDrinkCommand(
                normalizedQuery = "had coffee",
                containers = defaultContainers,
                unitSystem = UnitSystem.METRIC
            )
        )
        assertNull(
            HydrationCoachEngine.parseNaturalDrinkCommand(
                normalizedQuery = "coffee balance",
                containers = defaultContainers,
                unitSystem = UnitSystem.METRIC
            )
        )
        assertNull(
            HydrationCoachEngine.parseNaturalDrinkCommand(
                normalizedQuery = "should i log 250 ml water?",
                containers = defaultContainers,
                unitSystem = UnitSystem.METRIC
            )
        )
    }

    @Test
    fun analyzePatterns_identifiesPeakAndSlumpWindowsAndCaffeineShare() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.of(2026, 12, 20)
        val logs = listOf(
            // 3 morning logs
            WaterLogEntity(timestampEpochMs = today.atTime(8, 30).atZone(zone).toInstant().toEpochMilli(), localDate = today.toString(), beverageType = BeverageType.WATER.name, rawMl = 500, effectiveMl = 500, containerName = "Bottle"),
            WaterLogEntity(timestampEpochMs = today.atTime(9, 30).atZone(zone).toInstant().toEpochMilli(), localDate = today.toString(), beverageType = BeverageType.COFFEE.name, rawMl = 250, effectiveMl = 200, containerName = "Mug"),
            WaterLogEntity(timestampEpochMs = today.atTime(10, 15).atZone(zone).toInstant().toEpochMilli(), localDate = today.toString(), beverageType = BeverageType.WATER.name, rawMl = 500, effectiveMl = 500, containerName = "Bottle"),
            // 1 midday log, 0 afternoon logs
            WaterLogEntity(timestampEpochMs = today.atTime(12, 30).atZone(zone).toInstant().toEpochMilli(), localDate = today.toString(), beverageType = BeverageType.COFFEE.name, rawMl = 250, effectiveMl = 200, containerName = "Mug")
        )
        val snapshots = listOf(
            DailyGoalSnapshotEntity(localDate = today.toString(), targetMl = 2500, achievedMl = 1400, goalMet = false)
        )

        val insights = HydrationCoachEngine.analyzePatterns(
            last30Logs = logs,
            last30Snapshots = snapshots,
            reminderSettings = ReminderSettings(wakeHour = 7, sleepHour = 22),
            zoneId = zone
        )

        assertEquals("Morning (05:00–11:00)", insights.peakWindowLabel)
        assertEquals(50, insights.caffeineAndSodaSharePct)
        assertTrue(insights.insights.any { it.contains("coffee or soda") })
    }

    @Test
    fun respondToQuery_returnsActionableWorkoutCoffeeAndReminderAdvice() {
        val profile = UserHydrationProfile()
        val settings = ReminderSettings()
        val forecast = HydrationCoachEngine.buildPacingForecast(
            profile = profile,
            targetMl = 3000,
            todayEffectiveMl = 1000,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = settings,
            now = LocalDateTime.of(2026, 12, 20, 13, 0)
        )
        val patterns = HydrationCoachEngine.analyzePatterns(emptyList(), emptyList(), settings)
        val smartPlan = HydrationCoachEngine.recommendReminderSchedule(3000, defaultContainers, settings, patterns, UnitSystem.METRIC)

        val (workoutReply, workoutAction) = HydrationCoachEngine.respondToQuery(
            query = "I ran 60 minutes in the heat",
            profile = profile,
            targetMl = 3000,
            todayEffectiveMl = 1000,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = settings,
            forecast = forecast,
            patterns = patterns,
            smartReminder = smartPlan
        )
        assertTrue(workoutReply.contains("60-min"))
        assertTrue(workoutAction is HydraAiAction.LogDrink)
        assertEquals(BeverageType.ELECTROLYTE, (workoutAction as HydraAiAction.LogDrink).beverageType)

        val (coffeeReply, coffeeAction) = HydrationCoachEngine.respondToQuery(
            query = "Coffee balance",
            profile = profile,
            targetMl = 3000,
            todayEffectiveMl = 1000,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = settings,
            forecast = forecast,
            patterns = patterns,
            smartReminder = smartPlan
        )
        assertTrue(coffeeReply.contains("80% efficiency"))
        assertTrue(coffeeAction is HydraAiAction.LogDrink)
        assertTrue((coffeeAction as HydraAiAction.LogDrink).label.startsWith("Pair with"))

        val (_, reminderAction) = HydrationCoachEngine.respondToQuery(
            query = "best reminder interval?",
            profile = profile,
            targetMl = 3000,
            todayEffectiveMl = 1000,
            todayLogs = emptyList(),
            containers = defaultContainers,
            reminderSettings = settings,
            forecast = forecast,
            patterns = patterns,
            smartReminder = smartPlan
        )
        assertTrue(reminderAction is HydraAiAction.ApplySmartInterval)
    }
}
