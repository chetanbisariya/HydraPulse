package com.chetanbisariya.hydrapulse.domain.calculator

import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.BiologicalSex
import com.chetanbisariya.hydrapulse.domain.model.HydrationBreakdown
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin deterministic scientific hydration calculator.
 * All intermediate calculations use SI units (kg, mL, Celsius).
 */
object HydrationCalculator {

    const val MIN_SAFE_GOAL_ML = 1200
    const val MAX_SAFE_GOAL_ML = 6000
    const val ML_PER_FL_OZ = 29.5735
    const val KG_PER_LB = 0.45359237

    fun calculate(profile: UserHydrationProfile): HydrationBreakdown {
        val clampedWeight = profile.weightKg.coerceIn(25.0, 220.0)
        val clampedAge = profile.ageYears.coerceIn(10, 110)

        // 1. Base requirement: 33 mL per kg of body weight
        val baseWeightMl = (clampedWeight * 33.0).roundToInt()

        // 2. Age & biological sex physiological adjustment
        val sexAdjustment = when (profile.sex) {
            BiologicalSex.MALE -> 150
            BiologicalSex.FEMALE -> -100
            BiologicalSex.UNSPECIFIED -> 0
        }
        val ageAdjustment = when {
            clampedAge < 18 -> -200
            clampedAge >= 65 -> -150
            else -> 0
        }
        val ageSexAdjustmentMl = sexAdjustment + ageAdjustment

        // 3. Daily baseline activity tier
        val activityTierMl = profile.activityLevel.bonusMl

        // 4. Structured exercise duration & intensity
        val clampedExerciseMin = profile.dailyExerciseMinutes.coerceIn(0, 360)
        val exerciseDurationMl = ((clampedExerciseMin / 30.0) * profile.exerciseIntensity.mlPer30Min).roundToInt()

        // 5. Optional hardware step-counter bonus (50 mL per 1,000 steps above 4,000, capped at 600 mL)
        val stepBonusMl = if (profile.useStepSensorBonus && profile.dailyStepsObserved > 4000) {
            val extraThousands = (profile.dailyStepsObserved - 4000) / 1000.0
            min(600, (extraThousands * 50.0).roundToInt())
        } else {
            0
        }

        // 6. Local climate or manual ambient temperature & humidity heat-stress modifier
        val climateHeatMl = if (profile.useCustomTemperature) {
            calculateThermalBonus(
                tempC = profile.ambientTempC.coerceIn(-10.0, 55.0),
                humidityPercent = profile.ambientHumidityPercent.coerceIn(5, 100)
            )
        } else {
            profile.climateZone.bonusMl
        }

        // 7. Pregnancy & lactation modifiers
        var physiologicalMl = 0
        if (profile.isPregnant) physiologicalMl += 300
        if (profile.isBreastfeeding) physiologicalMl += 700

        val rawSum = baseWeightMl +
            ageSexAdjustmentMl +
            activityTierMl +
            exerciseDurationMl +
            stepBonusMl +
            climateHeatMl +
            physiologicalMl

        val computedTotalMl = roundToNearest50(rawSum.coerceIn(MIN_SAFE_GOAL_ML, MAX_SAFE_GOAL_ML))
        val finalTargetMl = if (profile.manualGoalOverrideEnabled) {
            roundToNearest50(profile.manualGoalMl.coerceIn(MIN_SAFE_GOAL_ML, MAX_SAFE_GOAL_ML))
        } else {
            computedTotalMl
        }

        return HydrationBreakdown(
            baseWeightMl = baseWeightMl,
            ageSexAdjustmentMl = ageSexAdjustmentMl,
            activityTierMl = activityTierMl,
            exerciseDurationMl = exerciseDurationMl,
            stepBonusMl = stepBonusMl,
            climateHeatMl = climateHeatMl,
            physiologicalMl = physiologicalMl,
            computedTotalMl = computedTotalMl,
            finalTargetMl = finalTargetMl,
            isManualOverride = profile.manualGoalOverrideEnabled
        )
    }

    fun calculateThermalBonus(tempC: Double, humidityPercent: Int): Int {
        if (tempC <= 20.0) return 0
        val tempExcess = tempC - 20.0
        val tempBonus = tempExcess * 32.0
        val humidityMultiplier = when {
            humidityPercent >= 75 -> 1.25
            humidityPercent >= 55 -> 1.10
            else -> 1.0
        }
        return min(900, max(0, (tempBonus * humidityMultiplier).roundToInt()))
    }

    fun effectiveHydrationMl(rawMl: Int, beverageType: BeverageType): Int {
        val safeRaw = max(0, rawMl)
        return (safeRaw * beverageType.hydrationFactor).roundToInt()
    }

    fun mlToFlOz(ml: Int): Double = ml / ML_PER_FL_OZ

    fun flOzToMl(flOz: Double): Int = (flOz * ML_PER_FL_OZ).roundToInt()

    fun kgToLb(kg: Double): Double = kg / KG_PER_LB

    fun lbToKg(lb: Double): Double = lb * KG_PER_LB

    fun formatVolume(ml: Int, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> {
                if (ml >= 1000 && ml % 100 == 0) {
                    String.format("%.1f L", ml / 1000.0)
                } else {
                    "$ml mL"
                }
            }
            UnitSystem.IMPERIAL -> {
                String.format("%.1f oz", mlToFlOz(ml))
            }
        }
    }

    private fun roundToNearest50(value: Int): Int {
        return ((value + 25) / 50) * 50
    }
}
