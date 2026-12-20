package com.chetanbisariya.hydrapulse.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chetanbisariya.hydrapulse.domain.model.ActivityLevel
import com.chetanbisariya.hydrapulse.domain.model.BiologicalSex
import com.chetanbisariya.hydrapulse.domain.model.ClimateZone
import com.chetanbisariya.hydrapulse.domain.model.ExerciseIntensity
import com.chetanbisariya.hydrapulse.domain.model.ReminderMode
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.ThemeMode
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hydrapulse_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val WEIGHT_KG = doublePreferencesKey("weight_kg")
        val AGE_YEARS = intPreferencesKey("age_years")
        val SEX = stringPreferencesKey("sex")
        val ACTIVITY_LEVEL = stringPreferencesKey("activity_level")
        val EXERCISE_MIN = intPreferencesKey("exercise_min")
        val EXERCISE_INTENSITY = stringPreferencesKey("exercise_intensity")
        val CLIMATE_ZONE = stringPreferencesKey("climate_zone")
        val USE_CUSTOM_TEMP = booleanPreferencesKey("use_custom_temp")
        val AMBIENT_TEMP_C = doublePreferencesKey("ambient_temp_c")
        val AMBIENT_HUMIDITY = intPreferencesKey("ambient_humidity")
        val IS_PREGNANT = booleanPreferencesKey("is_pregnant")
        val IS_BREASTFEEDING = booleanPreferencesKey("is_breastfeeding")
        val DAILY_STEPS = intPreferencesKey("daily_steps")
        val USE_STEP_SENSOR = booleanPreferencesKey("use_step_sensor")
        val MANUAL_OVERRIDE = booleanPreferencesKey("manual_override")
        val MANUAL_GOAL_ML = intPreferencesKey("manual_goal_ml")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val APP_LOCALE = stringPreferencesKey("app_locale")

        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MODE = stringPreferencesKey("reminder_mode")
        val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_min")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val WAKE_MIN = intPreferencesKey("wake_min")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val SLEEP_MIN = intPreferencesKey("sleep_min")
        val CUSTOM_TIMES = stringPreferencesKey("custom_times")
        val PAUSE_GOAL_MET = booleanPreferencesKey("pause_goal_met")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SNOOZE_UNTIL = longPreferencesKey("snooze_until")
    }

    val profileFlow: Flow<UserHydrationProfile> = context.dataStore.data.map { prefs ->
        UserHydrationProfile(
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70.0,
            ageYears = prefs[Keys.AGE_YEARS] ?: 30,
            sex = prefs[Keys.SEX]?.let { runCatching { BiologicalSex.valueOf(it) }.getOrNull() }
                ?: BiologicalSex.UNSPECIFIED,
            activityLevel = prefs[Keys.ACTIVITY_LEVEL]?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() }
                ?: ActivityLevel.MODERATE,
            dailyExerciseMinutes = prefs[Keys.EXERCISE_MIN] ?: 30,
            exerciseIntensity = prefs[Keys.EXERCISE_INTENSITY]?.let { runCatching { ExerciseIntensity.valueOf(it) }.getOrNull() }
                ?: ExerciseIntensity.MODERATE,
            climateZone = prefs[Keys.CLIMATE_ZONE]?.let { runCatching { ClimateZone.valueOf(it) }.getOrNull() }
                ?: ClimateZone.TEMPERATE,
            useCustomTemperature = prefs[Keys.USE_CUSTOM_TEMP] ?: false,
            ambientTempC = prefs[Keys.AMBIENT_TEMP_C] ?: 24.0,
            ambientHumidityPercent = prefs[Keys.AMBIENT_HUMIDITY] ?: 55,
            isPregnant = prefs[Keys.IS_PREGNANT] ?: false,
            isBreastfeeding = prefs[Keys.IS_BREASTFEEDING] ?: false,
            dailyStepsObserved = prefs[Keys.DAILY_STEPS] ?: 0,
            useStepSensorBonus = prefs[Keys.USE_STEP_SENSOR] ?: false,
            manualGoalOverrideEnabled = prefs[Keys.MANUAL_OVERRIDE] ?: false,
            manualGoalMl = prefs[Keys.MANUAL_GOAL_ML] ?: 2500,
            unitSystem = prefs[Keys.UNIT_SYSTEM]?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() }
                ?: UnitSystem.METRIC,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            appLocaleTag = prefs[Keys.APP_LOCALE] ?: ""
        )
    }

    val reminderSettingsFlow: Flow<ReminderSettings> = context.dataStore.data.map { prefs ->
        val rawCustom = prefs[Keys.CUSTOM_TIMES]
        val parsedTimes = if (rawCustom.isNullOrBlank()) {
            ReminderSettings().customTimes
        } else {
            rawCustom.split(",").map { it.trim() }.filter { it.matches(Regex("^\\d{2}:\\d{2}$")) }
        }
        ReminderSettings(
            enabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            mode = prefs[Keys.REMINDER_MODE]?.let { runCatching { ReminderMode.valueOf(it) }.getOrNull() }
                ?: ReminderMode.INTERVAL,
            intervalMinutes = prefs[Keys.REMINDER_INTERVAL_MIN] ?: 60,
            wakeHour = prefs[Keys.WAKE_HOUR] ?: 7,
            wakeMinute = prefs[Keys.WAKE_MIN] ?: 30,
            sleepHour = prefs[Keys.SLEEP_HOUR] ?: 22,
            sleepMinute = prefs[Keys.SLEEP_MIN] ?: 0,
            customTimes = parsedTimes.ifEmpty { ReminderSettings().customTimes },
            pauseWhenGoalMet = prefs[Keys.PAUSE_GOAL_MET] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            snoozeUntilEpochMs = prefs[Keys.SNOOZE_UNTIL] ?: 0L
        )
    }

    suspend fun getProfile(): UserHydrationProfile = profileFlow.first()

    suspend fun getReminderSettings(): ReminderSettings = reminderSettingsFlow.first()

    suspend fun saveProfile(profile: UserHydrationProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            prefs[Keys.AGE_YEARS] = profile.ageYears
            prefs[Keys.SEX] = profile.sex.name
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.EXERCISE_MIN] = profile.dailyExerciseMinutes
            prefs[Keys.EXERCISE_INTENSITY] = profile.exerciseIntensity.name
            prefs[Keys.CLIMATE_ZONE] = profile.climateZone.name
            prefs[Keys.USE_CUSTOM_TEMP] = profile.useCustomTemperature
            prefs[Keys.AMBIENT_TEMP_C] = profile.ambientTempC
            prefs[Keys.AMBIENT_HUMIDITY] = profile.ambientHumidityPercent
            prefs[Keys.IS_PREGNANT] = profile.isPregnant
            prefs[Keys.IS_BREASTFEEDING] = profile.isBreastfeeding
            prefs[Keys.DAILY_STEPS] = profile.dailyStepsObserved
            prefs[Keys.USE_STEP_SENSOR] = profile.useStepSensorBonus
            prefs[Keys.MANUAL_OVERRIDE] = profile.manualGoalOverrideEnabled
            prefs[Keys.MANUAL_GOAL_ML] = profile.manualGoalMl
            prefs[Keys.UNIT_SYSTEM] = profile.unitSystem.name
            prefs[Keys.THEME_MODE] = profile.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = profile.dynamicColor
            prefs[Keys.APP_LOCALE] = profile.appLocaleTag
        }
    }

    suspend fun saveReminderSettings(settings: ReminderSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = settings.enabled
            prefs[Keys.REMINDER_MODE] = settings.mode.name
            prefs[Keys.REMINDER_INTERVAL_MIN] = settings.intervalMinutes
            prefs[Keys.WAKE_HOUR] = settings.wakeHour
            prefs[Keys.WAKE_MIN] = settings.wakeMinute
            prefs[Keys.SLEEP_HOUR] = settings.sleepHour
            prefs[Keys.SLEEP_MIN] = settings.sleepMinute
            prefs[Keys.CUSTOM_TIMES] = settings.customTimes.joinToString(",")
            prefs[Keys.PAUSE_GOAL_MET] = settings.pauseWhenGoalMet
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.SNOOZE_UNTIL] = settings.snoozeUntilEpochMs
        }
    }

    suspend fun setSnoozeUntil(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SNOOZE_UNTIL] = epochMs
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
