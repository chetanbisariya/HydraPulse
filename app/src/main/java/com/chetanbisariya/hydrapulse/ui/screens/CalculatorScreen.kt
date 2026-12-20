package com.chetanbisariya.hydrapulse.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.ActivityLevel
import com.chetanbisariya.hydrapulse.domain.model.BiologicalSex
import com.chetanbisariya.hydrapulse.domain.model.ClimateZone
import com.chetanbisariya.hydrapulse.domain.model.ExerciseIntensity
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    uiState: HydraUiState,
    onUpdateProfile: ((UserHydrationProfile) -> UserHydrationProfile) -> Unit,
    onRefreshSteps: () -> Unit,
    onResetDefaults: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val persistedProfile = uiState.profile
    var draftProfile by remember(persistedProfile) { mutableStateOf(persistedProfile) }
    val breakdown = remember(draftProfile) { HydrationCalculator.calculate(draftProfile) }
    val animatedTargetMl by animateIntAsState(targetValue = breakdown.finalTargetMl, label = "target_ml")
    val unitSystem = draftProfile.unitSystem
    val haptics = LocalHapticFeedback.current

    val commitProfile: (UserHydrationProfile) -> Unit = { updated ->
        draftProfile = updated
        onUpdateProfile { updated }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recommended_daily_target),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (breakdown.isManualOverride) {
                            AssistChip(
                                onClick = {
                                    commitProfile(draftProfile.copy(manualGoalOverrideEnabled = false))
                                },
                                label = { Text(stringResource(R.string.manual_override_badge)) }
                            )
                        }
                    }
                    Text(
                        text = HydrationCalculator.formatVolume(animatedTargetMl, unitSystem),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (breakdown.isManualOverride) {
                        Text(
                            text = stringResource(
                                R.string.calculated_reference,
                                HydrationCalculator.formatVolume(breakdown.computedTotalMl, unitSystem)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BreakdownRow(stringResource(R.string.breakdown_base), breakdown.baseWeightMl, unitSystem)
                    BreakdownRow(stringResource(R.string.breakdown_age_sex), breakdown.ageSexAdjustmentMl, unitSystem)
                    BreakdownRow(stringResource(R.string.breakdown_activity), breakdown.activityTierMl, unitSystem)
                    BreakdownRow(stringResource(R.string.breakdown_exercise), breakdown.exerciseDurationMl, unitSystem)
                    if (breakdown.stepBonusMl > 0) {
                        BreakdownRow(stringResource(R.string.breakdown_steps), breakdown.stepBonusMl, unitSystem)
                    }
                    BreakdownRow(stringResource(R.string.breakdown_climate), breakdown.climateHeatMl, unitSystem)
                    if (breakdown.physiologicalMl > 0) {
                        BreakdownRow(stringResource(R.string.breakdown_physiological), breakdown.physiologicalMl, unitSystem)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.body_metrics_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    val weightDisplay = if (unitSystem == UnitSystem.METRIC) {
                        "${draftProfile.weightKg.roundToInt()} kg"
                    } else {
                        "${HydrationCalculator.kgToLb(draftProfile.weightKg).roundToInt()} lb"
                    }
                    StepperHeader(
                        label = "${stringResource(R.string.weight_label)}: $weightDisplay",
                        onDecrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextKg = (draftProfile.weightKg - 1.0).coerceIn(30.0, 160.0)
                            commitProfile(draftProfile.copy(weightKg = nextKg))
                        },
                        onIncrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextKg = (draftProfile.weightKg + 1.0).coerceIn(30.0, 160.0)
                            commitProfile(draftProfile.copy(weightKg = nextKg))
                        }
                    )
                    Slider(
                        value = draftProfile.weightKg.toFloat(),
                        onValueChange = { kg -> draftProfile = draftProfile.copy(weightKg = kg.roundToInt().toDouble()) },
                        onValueChangeFinished = { commitProfile(draftProfile) },
                        valueRange = 30f..160f
                    )

                    StepperHeader(
                        label = "${stringResource(R.string.age_label)}: ${draftProfile.ageYears}",
                        onDecrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextAge = (draftProfile.ageYears - 1).coerceIn(12, 95)
                            commitProfile(draftProfile.copy(ageYears = nextAge))
                        },
                        onIncrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextAge = (draftProfile.ageYears + 1).coerceIn(12, 95)
                            commitProfile(draftProfile.copy(ageYears = nextAge))
                        }
                    )
                    Slider(
                        value = draftProfile.ageYears.toFloat(),
                        onValueChange = { age -> draftProfile = draftProfile.copy(ageYears = age.roundToInt()) },
                        onValueChangeFinished = { commitProfile(draftProfile) },
                        valueRange = 12f..95f
                    )

                    Text(stringResource(R.string.sex_label), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BiologicalSex.entries.forEach { sex ->
                            FilterChip(
                                selected = draftProfile.sex == sex,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitProfile(draftProfile.copy(sex = sex))
                                },
                                label = { Text(sexLabel(sex)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.activity_exercise_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityLevel.entries.forEach { level ->
                            FilterChip(
                                selected = draftProfile.activityLevel == level,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitProfile(draftProfile.copy(activityLevel = level))
                                },
                                label = { Text(activityLabel(level)) }
                            )
                        }
                    }

                    StepperHeader(
                        label = "${stringResource(R.string.workout_minutes_label)}: ${draftProfile.dailyExerciseMinutes} min",
                        onDecrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextMin = (draftProfile.dailyExerciseMinutes - 5).coerceIn(0, 180)
                            commitProfile(draftProfile.copy(dailyExerciseMinutes = nextMin))
                        },
                        onIncrease = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextMin = (draftProfile.dailyExerciseMinutes + 5).coerceIn(0, 180)
                            commitProfile(draftProfile.copy(dailyExerciseMinutes = nextMin))
                        }
                    )
                    Slider(
                        value = draftProfile.dailyExerciseMinutes.toFloat(),
                        onValueChange = { mins -> draftProfile = draftProfile.copy(dailyExerciseMinutes = (mins / 5f).roundToInt() * 5) },
                        onValueChangeFinished = { commitProfile(draftProfile) },
                        valueRange = 0f..180f
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExerciseIntensity.entries.forEach { intensity ->
                            FilterChip(
                                selected = draftProfile.exerciseIntensity == intensity,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitProfile(draftProfile.copy(exerciseIntensity = intensity))
                                },
                                label = { Text(intensityLabel(intensity)) }
                            )
                        }
                    }

                    if (uiState.isStepSensorAvailable) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.step_sensor_title), fontWeight = FontWeight.Medium)
                                Text(
                                    text = stringResource(R.string.steps_count_label, draftProfile.dailyStepsObserved),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draftProfile.useStepSensorBonus,
                                onCheckedChange = { enabled ->
                                    commitProfile(draftProfile.copy(useStepSensorBonus = enabled))
                                    if (enabled) onRefreshSteps()
                                }
                            )
                        }
                        if (draftProfile.useStepSensorBonus) {
                            OutlinedButton(onClick = onRefreshSteps) {
                                Text(stringResource(R.string.sync_local_steps))
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.climate_physiological_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClimateZone.entries.forEach { zone ->
                            FilterChip(
                                selected = !draftProfile.useCustomTemperature && draftProfile.climateZone == zone,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitProfile(draftProfile.copy(climateZone = zone, useCustomTemperature = false))
                                },
                                label = { Text(climateLabel(zone)) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.custom_temp_humidity_label))
                        Switch(
                            checked = draftProfile.useCustomTemperature,
                            onCheckedChange = { enabled -> commitProfile(draftProfile.copy(useCustomTemperature = enabled)) }
                        )
                    }

                    if (draftProfile.useCustomTemperature) {
                        val tempC = draftProfile.ambientTempC.roundToInt()
                        val tempLabel = if (unitSystem == UnitSystem.METRIC) {
                            "$tempC °C"
                        } else {
                            val tempF = (draftProfile.ambientTempC * 9.0 / 5.0 + 32.0).roundToInt()
                            "$tempF °F ($tempC °C)"
                        }
                        StepperHeader(
                            label = "${stringResource(R.string.ambient_temp_label)}: $tempLabel",
                            onDecrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextT = (draftProfile.ambientTempC - 1.0).coerceIn(5.0, 48.0)
                                commitProfile(draftProfile.copy(ambientTempC = nextT))
                            },
                            onIncrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextT = (draftProfile.ambientTempC + 1.0).coerceIn(5.0, 48.0)
                                commitProfile(draftProfile.copy(ambientTempC = nextT))
                            }
                        )
                        Slider(
                            value = draftProfile.ambientTempC.toFloat(),
                            onValueChange = { t -> draftProfile = draftProfile.copy(ambientTempC = t.roundToInt().toDouble()) },
                            onValueChangeFinished = { commitProfile(draftProfile) },
                            valueRange = 5f..48f
                        )
                        StepperHeader(
                            label = "${stringResource(R.string.humidity_label)}: ${draftProfile.ambientHumidityPercent}%",
                            onDecrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextH = (draftProfile.ambientHumidityPercent - 5).coerceIn(10, 100)
                                commitProfile(draftProfile.copy(ambientHumidityPercent = nextH))
                            },
                            onIncrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextH = (draftProfile.ambientHumidityPercent + 5).coerceIn(10, 100)
                                commitProfile(draftProfile.copy(ambientHumidityPercent = nextH))
                            }
                        )
                        Slider(
                            value = draftProfile.ambientHumidityPercent.toFloat(),
                            onValueChange = { h -> draftProfile = draftProfile.copy(ambientHumidityPercent = h.roundToInt()) },
                            onValueChangeFinished = { commitProfile(draftProfile) },
                            valueRange = 10f..100f
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.pregnant_modifier))
                        Switch(
                            checked = draftProfile.isPregnant,
                            onCheckedChange = { v -> commitProfile(draftProfile.copy(isPregnant = v)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.breastfeeding_modifier))
                        Switch(
                            checked = draftProfile.isBreastfeeding,
                            onCheckedChange = { v -> commitProfile(draftProfile.copy(isBreastfeeding = v)) }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.manual_goal_override))
                        Switch(
                            checked = draftProfile.manualGoalOverrideEnabled,
                            onCheckedChange = { v -> commitProfile(draftProfile.copy(manualGoalOverrideEnabled = v)) }
                        )
                    }
                    if (draftProfile.manualGoalOverrideEnabled) {
                        StepperHeader(
                            label = HydrationCalculator.formatVolume(draftProfile.manualGoalMl, unitSystem),
                            onDecrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextMl = (draftProfile.manualGoalMl - 50).coerceIn(1200, 5500)
                                commitProfile(draftProfile.copy(manualGoalMl = nextMl))
                            },
                            onIncrease = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextMl = (draftProfile.manualGoalMl + 50).coerceIn(1200, 5500)
                                commitProfile(draftProfile.copy(manualGoalMl = nextMl))
                            }
                        )
                        Slider(
                            value = draftProfile.manualGoalMl.toFloat(),
                            onValueChange = { ml ->
                                val rounded = (ml / 50f).roundToInt() * 50
                                draftProfile = draftProfile.copy(manualGoalMl = rounded)
                            },
                            onValueChangeFinished = { commitProfile(draftProfile) },
                            valueRange = 1200f..5500f
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onResetDefaults()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.reset_defaults))
            }
        }

        item {
            Text(
                text = stringResource(R.string.wellness_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepperHeader(
    label: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(onClick = onDecrease, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.decrease), modifier = Modifier.size(18.dp))
            }
            FilledTonalIconButton(onClick = onIncrease, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.increase), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun sexLabel(sex: BiologicalSex): String = when (sex) {
    BiologicalSex.FEMALE -> stringResource(R.string.sex_female)
    BiologicalSex.MALE -> stringResource(R.string.sex_male)
    BiologicalSex.UNSPECIFIED -> stringResource(R.string.sex_unspecified)
}

@Composable
private fun activityLabel(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> stringResource(R.string.activity_sedentary)
    ActivityLevel.LIGHT -> stringResource(R.string.activity_light)
    ActivityLevel.MODERATE -> stringResource(R.string.activity_moderate)
    ActivityLevel.ACTIVE -> stringResource(R.string.activity_active)
    ActivityLevel.ATHLETE -> stringResource(R.string.activity_athlete)
}

@Composable
private fun intensityLabel(intensity: ExerciseIntensity): String = when (intensity) {
    ExerciseIntensity.LOW -> stringResource(R.string.intensity_low)
    ExerciseIntensity.MODERATE -> stringResource(R.string.intensity_moderate)
    ExerciseIntensity.VIGOROUS -> stringResource(R.string.intensity_vigorous)
}

@Composable
private fun climateLabel(zone: ClimateZone): String = when (zone) {
    ClimateZone.COOL -> stringResource(R.string.climate_cool)
    ClimateZone.TEMPERATE -> stringResource(R.string.climate_temperate)
    ClimateZone.WARM -> stringResource(R.string.climate_warm)
    ClimateZone.HOT_HUMID -> stringResource(R.string.climate_hot_humid)
}

@Composable
private fun BreakdownRow(label: String, valueMl: Int, unitSystem: UnitSystem) {
    val prefix = if (valueMl > 0) "+" else ""
    val formatted = if (valueMl < 0) {
        "-${HydrationCalculator.formatVolume(-valueMl, unitSystem)}"
    } else {
        "$prefix${HydrationCalculator.formatVolume(valueMl, unitSystem)}"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(text = formatted, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
