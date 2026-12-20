package com.chetanbisariya.hydrapulse.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.ui.components.HydrationHistoryBarChart
import com.chetanbisariya.hydrapulse.ui.components.MonthlyGoalHeatmap
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraUiState
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    uiState: HydraUiState,
    modifier: Modifier = Modifier
) {
    var selectedDays by remember { mutableIntStateOf(7) }
    var selectedBeverageKey by remember { mutableStateOf<String?>(null) }
    val unitSystem = uiState.profile.unitSystem

    val cutoffDate = LocalDate.now().minusDays((selectedDays - 1).toLong()).toString()
    val windowSnapshots = remember(uiState.last30Snapshots, cutoffDate) {
        uiState.last30Snapshots.filter { it.localDate >= cutoffDate }
    }
    val avgMl = if (windowSnapshots.isNotEmpty()) {
        windowSnapshots.map { it.achievedMl }.average().roundToInt()
    } else {
        0
    }
    val goalMetCount = windowSnapshots.count { it.goalMet }

    val bevGroups = remember(uiState.last30Logs) {
        uiState.last30Logs
            .groupBy { it.beverageType }
            .mapValues { (_, logs) ->
                Triple(
                    logs.sumOf { it.effectiveMl },
                    logs.sumOf { it.rawMl },
                    logs.size
                )
            }
            .entries
            .sortedByDescending { it.value.first }
    }
    val grandTotal = bevGroups.sumOf { it.value.first }.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = stringResource(R.string.current_streak),
                    value = "${uiState.currentStreakDays}d",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = stringResource(R.string.best_streak),
                    value = "${uiState.bestStreakDays}d",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = stringResource(R.string.daily_average),
                    value = HydrationCalculator.formatVolume(avgMl, unitSystem),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val patterns = uiState.aiPatterns
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = stringResource(R.string.ai_habit_insights_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (patterns.peakWindowLabel != null || patterns.slumpWindowLabel != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            patterns.peakWindowLabel?.let { peak ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Peak: $peak",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            patterns.slumpWindowLabel?.let { slump ->
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Low: $slump",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                    patterns.insights.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.intake_trend_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.goal_met_days_summary, goalMetCount, selectedDays),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedDays == 7,
                                onClick = { selectedDays = 7 },
                                label = { Text("7D") }
                            )
                            FilterChip(
                                selected = selectedDays == 30,
                                onClick = { selectedDays = 30 },
                                label = { Text("30D") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HydrationHistoryBarChart(
                        snapshots = uiState.last30Snapshots,
                        fallbackGoalMl = uiState.breakdown.finalTargetMl,
                        daysCount = selectedDays,
                        unitSystem = unitSystem
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.monthly_heatmap_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    MonthlyGoalHeatmap(
                        snapshots = uiState.last30Snapshots,
                        fallbackGoalMl = uiState.breakdown.finalTargetMl,
                        unitSystem = unitSystem
                    )
                }
            }
        }

        if (bevGroups.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.beverage_mix_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        bevGroups.forEach { (bevName, stats) ->
                            val (effectiveMl, rawMl, count) = stats
                            val frac = effectiveMl.toFloat() / grandTotal.toFloat()
                            val bevType = runCatching { BeverageType.valueOf(bevName) }.getOrDefault(BeverageType.WATER)
                            val isSelected = selectedBeverageKey == bevName
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedBeverageKey = if (isSelected) null else bevName
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${beverageDisplayLabel(bevType)} ($count)",
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        HydrationCalculator.formatVolume(effectiveMl, unitSystem),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = "${(frac * 100).roundToInt()}% of total • ${HydrationCalculator.formatVolume(rawMl, unitSystem)} raw",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun beverageDisplayLabel(type: BeverageType): String = when (type) {
    BeverageType.WATER -> stringResource(R.string.bev_water)
    BeverageType.ELECTROLYTE -> stringResource(R.string.bev_electrolyte)
    BeverageType.MILK -> stringResource(R.string.bev_milk)
    BeverageType.HERBAL_TEA -> stringResource(R.string.bev_herbal_tea)
    BeverageType.TEA -> stringResource(R.string.bev_tea)
    BeverageType.JUICE -> stringResource(R.string.bev_juice)
    BeverageType.COFFEE -> stringResource(R.string.bev_coffee)
    BeverageType.SODA -> stringResource(R.string.bev_soda)
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
