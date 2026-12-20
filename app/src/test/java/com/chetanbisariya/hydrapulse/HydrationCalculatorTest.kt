package com.chetanbisariya.hydrapulse

import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.ActivityLevel
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.BiologicalSex
import com.chetanbisariya.hydrapulse.domain.model.ClimateZone
import com.chetanbisariya.hydrapulse.domain.model.ExerciseIntensity
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationCalculatorTest {

    @Test
    fun baselineAdultCalculation_isDeterministic() {
        val profile = UserHydrationProfile(
            weightKg = 70.0,
            ageYears = 30,
            sex = BiologicalSex.UNSPECIFIED,
            activityLevel = ActivityLevel.SEDENTARY,
            dailyExerciseMinutes = 0,
            climateZone = ClimateZone.COOL
        )
        // 70 * 33 = 2310 -> rounded to nearest 50 = 2300
        val breakdown = HydrationCalculator.calculate(profile)
        assertEquals(2310, breakdown.baseWeightMl)
        assertEquals(2300, breakdown.computedTotalMl)
        assertEquals(2300, breakdown.finalTargetMl)
    }

    @Test
    fun activeHotClimateWithWorkout_addsExpectedModifiers() {
        val profile = UserHydrationProfile(
            weightKg = 80.0,
            ageYears = 28,
            sex = BiologicalSex.MALE,
            activityLevel = ActivityLevel.ACTIVE,
            dailyExerciseMinutes = 60,
            exerciseIntensity = ExerciseIntensity.VIGOROUS,
            climateZone = ClimateZone.HOT_HUMID
        )
        // base = 2640, sex = +150, activity = +650, exercise = 1000, climate = +700 => 5140 -> 5150
        val breakdown = HydrationCalculator.calculate(profile)
        assertEquals(2640, breakdown.baseWeightMl)
        assertEquals(150, breakdown.ageSexAdjustmentMl)
        assertEquals(650, breakdown.activityTierMl)
        assertEquals(1000, breakdown.exerciseDurationMl)
        assertEquals(700, breakdown.climateHeatMl)
        assertEquals(5150, breakdown.finalTargetMl)
    }

    @Test
    fun pregnancyAndBreastfeedingModifiers_applyCorrectly() {
        val profile = UserHydrationProfile(
            weightKg = 60.0,
            ageYears = 29,
            sex = BiologicalSex.FEMALE,
            activityLevel = ActivityLevel.LIGHT,
            dailyExerciseMinutes = 0,
            climateZone = ClimateZone.TEMPERATE,
            isPregnant = true,
            isBreastfeeding = false
        )
        // base = 1980, sex = -100, activity = +200, climate = +150, pregnant = +300 => 2530 -> 2550
        val breakdown = HydrationCalculator.calculate(profile)
        assertEquals(300, breakdown.physiologicalMl)
        assertEquals(2550, breakdown.finalTargetMl)
    }

    @Test
    fun manualOverride_respectsSafeBounds() {
        val profile = UserHydrationProfile(
            manualGoalOverrideEnabled = true,
            manualGoalMl = 3200
        )
        val breakdown = HydrationCalculator.calculate(profile)
        assertTrue(breakdown.isManualOverride)
        assertEquals(3200, breakdown.finalTargetMl)
    }

    @Test
    fun beverageEffectiveHydrationFactors_calculateAccurately() {
        assertEquals(250, HydrationCalculator.effectiveHydrationMl(250, BeverageType.WATER))
        assertEquals(200, HydrationCalculator.effectiveHydrationMl(250, BeverageType.COFFEE))
        assertEquals(275, HydrationCalculator.effectiveHydrationMl(250, BeverageType.ELECTROLYTE))
    }

    @Test
    fun unitConversions_roundTripWithinTolerance() {
        val oz = HydrationCalculator.mlToFlOz(500)
        val backToMl = HydrationCalculator.flOzToMl(oz)
        assertEquals(500, backToMl)
    }

    @Test
    fun stepSensorBonus_appliesAbove4000AndCapsAt600() {
        val baseProfile = UserHydrationProfile(
            weightKg = 70.0,
            ageYears = 30,
            sex = BiologicalSex.UNSPECIFIED,
            activityLevel = ActivityLevel.SEDENTARY,
            dailyExerciseMinutes = 0,
            climateZone = ClimateZone.COOL,
            useStepSensorBonus = true,
            dailyStepsObserved = 10000
        )
        // (10000 - 4000) / 1000 * 50 = 300 mL
        assertEquals(300, HydrationCalculator.calculate(baseProfile).stepBonusMl)

        val capped = baseProfile.copy(dailyStepsObserved = 25000)
        assertEquals(600, HydrationCalculator.calculate(capped).stepBonusMl)
    }

    @Test
    fun customTemperatureAndHumidity_calculatesThermalBonus() {
        val profile = UserHydrationProfile(
            useCustomTemperature = true,
            ambientTempC = 30.0,
            ambientHumidityPercent = 80
        )
        // (30 - 20) * 32 * 1.25 = 400 mL
        assertEquals(400, HydrationCalculator.calculate(profile).climateHeatMl)
    }
}
