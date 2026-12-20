package com.chetanbisariya.hydrapulse.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.ui.components.HydrationWaveGauge
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    uiState: HydraUiState,
    onLogDrink: (Int, BeverageType, String) -> Unit,
    onDeleteLog: (WaterLogEntity) -> Unit,
    onToggleReminders: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedBeverage by remember { mutableStateOf(BeverageType.WATER) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showSummaryOnGauge by remember { mutableStateOf(false) }
    var recentLogFeedback by remember { mutableStateOf<String?>(null) }

    val unitSystem = uiState.profile.unitSystem
    var customAmountText by remember(unitSystem, showCustomDialog) {
        mutableStateOf(if (unitSystem == UnitSystem.METRIC) "250" else "8.0")
    }

    val haptics = LocalHapticFeedback.current
    val targetMl = uiState.breakdown.finalTargetMl
    val achievedMl = uiState.todayEffectiveMl
    val remainingMl = (targetMl - achievedMl).coerceAtLeast(0)
    val overMl = (achievedMl - targetMl).coerceAtLeast(0)
    val progress = if (targetMl > 0) achievedMl.toFloat() / targetMl.toFloat() else 0f
    val percentInt = (progress * 100f).roundToInt().coerceAtMost(999)
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    LaunchedEffect(recentLogFeedback) {
        if (recentLogFeedback != null) {
            delay(2.seconds)
            recentLogFeedback = null
        }
    }

    val logWithFeedback: (Int, BeverageType, String) -> Unit = { rawMl, bev, name ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onLogDrink(rawMl, bev, name)
        recentLogFeedback = "$name • ${HydrationCalculator.formatVolume(rawMl, unitSystem)}"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val primaryLabel = if (showSummaryOnGauge) {
                        pluralStringResource(
                            R.plurals.drinks_count_today,
                            uiState.todayLogs.size,
                            uiState.todayLogs.size
                        )
                    } else {
                        HydrationCalculator.formatVolume(achievedMl, unitSystem)
                    }
                    val secondaryLabel = if (showSummaryOnGauge) {
                        if (overMl > 0) {
                            stringResource(R.string.over_goal_by, HydrationCalculator.formatVolume(overMl, unitSystem))
                        } else {
                            stringResource(R.string.remaining_today, HydrationCalculator.formatVolume(remainingMl, unitSystem))
                        }
                    } else {
                        stringResource(
                            R.string.goal_target_label,
                            HydrationCalculator.formatVolume(targetMl, unitSystem)
                        )
                    }

                    HydrationWaveGauge(
                        progress = progress,
                        primaryLabel = primaryLabel,
                        secondaryLabel = secondaryLabel,
                        percentText = "$percentInt%",
                        onClick = { showSummaryOnGauge = !showSummaryOnGauge }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tap_gauge_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (remainingMl == 0) {
                            if (overMl > 0) {
                                "${stringResource(R.string.daily_goal_reached)} (+${HydrationCalculator.formatVolume(overMl, unitSystem)})"
                            } else {
                                stringResource(R.string.daily_goal_reached)
                            }
                        } else {
                            stringResource(
                                R.string.remaining_today,
                                HydrationCalculator.formatVolume(remainingMl, unitSystem)
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleReminders()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (uiState.reminderSettings.enabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    text = if (uiState.reminderSettings.enabled && uiState.nextReminderTimeFormatted != null) {
                                        stringResource(R.string.next_reminder_at, uiState.nextReminderTimeFormatted)
                                    } else {
                                        stringResource(R.string.reminders_paused)
                                    }
                                )
                            }
                        )
                        IconButton(onClick = onOpenReminders) {
                            Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.nav_reminders))
                        }
                        IconButton(onClick = onOpenCalculator) {
                            Icon(Icons.Default.Calculate, contentDescription = stringResource(R.string.nav_calculator))
                        }
                    }

                    AnimatedVisibility(
                        visible = recentLogFeedback != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text(
                                text = recentLogFeedback?.let {
                                    stringResource(R.string.logged_drink_toast, it, beverageLabel(selectedBeverage))
                                } ?: "",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.beverage_type_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeverageType.entries) { bev ->
                    val factorPct = (bev.hydrationFactor * 100).toInt()
                    FilterChip(
                        selected = selectedBeverage == bev,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedBeverage = bev
                        },
                        label = { Text("${beverageLabel(bev)} ($factorPct%)") }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.quick_add_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { showCustomDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.custom_amount))
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(uiState.containers, key = { it.id }) { container ->
                    ElevatedButton(
                        onClick = {
                            logWithFeedback(container.volumeMl, selectedBeverage, container.name)
                        }
                    ) {
                        Icon(Icons.Default.LocalDrink, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(container.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                HydrationCalculator.formatVolume(container.volumeMl, unitSystem),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            val forecast = uiState.aiForecast
            val recVol = HydrationCalculator.formatVolume(forecast.recommendedDoseMl, unitSystem)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.ai_coach_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ai_momentum_badge, forecast.momentumScore),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = forecast.headline,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = forecast.coachTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (remainingMl > 0) {
                            FilledTonalButton(
                                onClick = {
                                    logWithFeedback(
                                        forecast.recommendedDoseMl,
                                        forecast.recommendedBeverage,
                                        forecast.recommendedContainerName
                                    )
                                }
                            ) {
                                Icon(Icons.Default.LocalDrink, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "${forecast.recommendedContainerName} ($recVol) • ${beverageLabel(forecast.recommendedBeverage)}"
                                )
                            }
                        }
                        TextButton(onClick = onOpenAiCoach) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_ask_cta))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.today_logs_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (uiState.todayLogs.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.no_logs_today),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(uiState.todayLogs, key = { it.id }) { log ->
                val bev = runCatching { BeverageType.valueOf(log.beverageType) }.getOrDefault(BeverageType.WATER)
                val timeStr = Instant.ofEpochMilli(log.timestampEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .format(timeFormatter)

                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteLog(log)
                            true
                        } else {
                            false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    modifier = Modifier.animateItem(),
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.containerName} • ${beverageLabel(bev)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "$timeStr • ${HydrationCalculator.formatVolume(log.effectiveMl, unitSystem)} effective (${HydrationCalculator.formatVolume(log.rawMl, unitSystem)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { logWithFeedback(log.rawMl, bev, log.containerName) }) {
                                Icon(Icons.Default.Replay, contentDescription = stringResource(R.string.repeat_log))
                            }
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDeleteLog(log)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        val parsedMl = if (unitSystem == UnitSystem.METRIC) {
            customAmountText.toIntOrNull()
        } else {
            customAmountText.toDoubleOrNull()?.let { HydrationCalculator.flOzToMl(it) }
        }
        val isValid = parsedMl != null && parsedMl in 25..2500
        val presets = if (unitSystem == UnitSystem.METRIC) {
            listOf("150", "250", "350", "500")
        } else {
            listOf("5.0", "8.0", "12.0", "16.0")
        }

        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(stringResource(R.string.custom_amount)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = customAmountText == preset,
                                onClick = { customAmountText = preset },
                                label = {
                                    Text(if (unitSystem == UnitSystem.METRIC) "$preset mL" else "$preset oz")
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { input ->
                            customAmountText = if (unitSystem == UnitSystem.METRIC) {
                                input.filter { it.isDigit() }
                            } else {
                                var seenDot = false
                                input.filter { ch ->
                                    if (ch == '.' && !seenDot) {
                                        seenDot = true
                                        true
                                    } else {
                                        ch.isDigit()
                                    }
                                }
                            }
                        },
                        label = { Text(if (unitSystem == UnitSystem.METRIC) "mL" else "fl oz") },
                        singleLine = true,
                        isError = !isValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (unitSystem == UnitSystem.METRIC) KeyboardType.Number else KeyboardType.Decimal
                        ),
                        supportingText = {
                            if (!isValid) {
                                Text(
                                    stringResource(
                                        if (unitSystem == UnitSystem.METRIC) R.string.invalid_volume_metric
                                        else R.string.invalid_volume_imperial
                                    )
                                )
                            } else {
                                val eff = HydrationCalculator.effectiveHydrationMl(parsedMl, selectedBeverage)
                                val pct = (selectedBeverage.hydrationFactor * 100).roundToInt()
                                Text(
                                    stringResource(
                                        R.string.effective_hydration_preview,
                                        HydrationCalculator.formatVolume(eff, unitSystem),
                                        pct
                                    )
                                )
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        val ml = parsedMl ?: return@TextButton
                        logWithFeedback(ml, selectedBeverage, "Custom")
                        showCustomDialog = false
                    }
                ) {
                    Text(stringResource(R.string.add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun beverageLabel(type: BeverageType): String = when (type) {
    BeverageType.WATER -> stringResource(R.string.bev_water)
    BeverageType.ELECTROLYTE -> stringResource(R.string.bev_electrolyte)
    BeverageType.MILK -> stringResource(R.string.bev_milk)
    BeverageType.HERBAL_TEA -> stringResource(R.string.bev_herbal_tea)
    BeverageType.TEA -> stringResource(R.string.bev_tea)
    BeverageType.JUICE -> stringResource(R.string.bev_juice)
    BeverageType.COFFEE -> stringResource(R.string.bev_coffee)
    BeverageType.SODA -> stringResource(R.string.bev_soda)
}
