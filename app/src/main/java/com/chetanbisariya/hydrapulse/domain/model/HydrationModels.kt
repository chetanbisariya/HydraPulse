package com.chetanbisariya.hydrapulse.domain.model

enum class UnitSystem {
    METRIC,
    IMPERIAL
}

enum class BiologicalSex {
    FEMALE,
    MALE,
    UNSPECIFIED
}

enum class ActivityLevel(val bonusMl: Int) {
    SEDENTARY(0),
    LIGHT(200),
    MODERATE(400),
    ACTIVE(650),
    ATHLETE(950)
}

enum class ExerciseIntensity(val mlPer30Min: Int) {
    LOW(250),
    MODERATE(350),
    VIGOROUS(500)
}

enum class ClimateZone(val bonusMl: Int, val defaultTempC: Double) {
    COOL(0, 15.0),
    TEMPERATE(150, 22.0),
    WARM(400, 30.0),
    HOT_HUMID(700, 36.0)
}

enum class BeverageType(val hydrationFactor: Double) {
    WATER(1.00),
    ELECTROLYTE(1.10),
    MILK(1.05),
    HERBAL_TEA(0.98),
    TEA(0.95),
    JUICE(0.85),
    COFFEE(0.80),
    SODA(0.75)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserHydrationProfile(
    val weightKg: Double = 70.0,
    val ageYears: Int = 30,
    val sex: BiologicalSex = BiologicalSex.UNSPECIFIED,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val dailyExerciseMinutes: Int = 30,
    val exerciseIntensity: ExerciseIntensity = ExerciseIntensity.MODERATE,
    val climateZone: ClimateZone = ClimateZone.TEMPERATE,
    val useCustomTemperature: Boolean = false,
    val ambientTempC: Double = 24.0,
    val ambientHumidityPercent: Int = 55,
    val isPregnant: Boolean = false,
    val isBreastfeeding: Boolean = false,
    val dailyStepsObserved: Int = 0,
    val useStepSensorBonus: Boolean = false,
    val manualGoalOverrideEnabled: Boolean = false,
    val manualGoalMl: Int = 2500,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val appLocaleTag: String = ""
)

data class HydrationBreakdown(
    val baseWeightMl: Int,
    val ageSexAdjustmentMl: Int,
    val activityTierMl: Int,
    val exerciseDurationMl: Int,
    val stepBonusMl: Int,
    val climateHeatMl: Int,
    val physiologicalMl: Int,
    val computedTotalMl: Int,
    val finalTargetMl: Int,
    val isManualOverride: Boolean
)
