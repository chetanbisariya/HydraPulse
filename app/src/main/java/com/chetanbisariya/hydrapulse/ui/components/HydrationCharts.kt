package com.chetanbisariya.hydrapulse.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HydrationWaveGauge(
    progress: Float,
    primaryLabel: String,
    secondaryLabel: String,
    percentText: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clampedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "hydration_progress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave_phase")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "gauge_scale"
    )
    val haptics = LocalHapticFeedback.current

    val clipCircle = remember { Path() }
    val wavePath = remember { Path() }
    val wavePath2 = remember { Path() }

    val primaryColor = if (progress >= 1f) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .size(230.dp)
            .scale(scale)
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(230.dp)) {
            val strokePx = 14.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val innerRadius = radius - strokePx * 0.75f
            clipCircle.reset()
            clipCircle.addOval(
                Rect(
                    left = center.x - innerRadius,
                    top = center.y - innerRadius,
                    right = center.x + innerRadius,
                    bottom = center.y + innerRadius
                )
            )

            clipPath(clipCircle) {
                drawRect(
                    color = trackColor.copy(alpha = 0.35f),
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f)
                )

                val fillTopY = (center.y + innerRadius) - (innerRadius * 2f * clampedProgress)
                val amplitude = 7.dp.toPx()

                wavePath.reset()
                wavePath.moveTo(center.x - innerRadius, center.y + innerRadius)
                var x = center.x - innerRadius
                val step = 8f
                while (x <= center.x + innerRadius + step) {
                    val relX = (x - (center.x - innerRadius)) / (innerRadius * 2f)
                    val y = fillTopY + sin(relX * 2f * PI.toFloat() + wavePhase) * amplitude
                    wavePath.lineTo(x, y)
                    x += step
                }
                wavePath.lineTo(center.x + innerRadius, center.y + innerRadius)
                wavePath.close()
                drawPath(path = wavePath, color = primaryColor.copy(alpha = 0.28f))

                wavePath2.reset()
                wavePath2.moveTo(center.x - innerRadius, center.y + innerRadius)
                var x2 = center.x - innerRadius
                while (x2 <= center.x + innerRadius + step) {
                    val relX = (x2 - (center.x - innerRadius)) / (innerRadius * 2f)
                    val y = fillTopY + sin(relX * 2.4f * PI.toFloat() - wavePhase * 1.2f) * (amplitude * 0.7f)
                    wavePath2.lineTo(x2, y)
                    x2 += step
                }
                wavePath2.lineTo(center.x + innerRadius, center.y + innerRadius)
                wavePath2.close()
                drawPath(path = wavePath2, color = secondaryColor.copy(alpha = 0.22f))
            }

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            drawArc(
                color = primaryColor,
                startAngle = -90f,
                sweepAngle = 360f * clampedProgress,
                useCenter = false,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        AnimatedContent(targetState = Triple(percentText, primaryLabel, secondaryLabel), label = "gauge_labels") { (pct, prim, sec) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = pct,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = prim,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = sec,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private data class ChartBarPoint(
    val date: LocalDate,
    val dayLabel: String,
    val achievedMl: Int,
    val targetMl: Int
)

@Composable
fun HydrationHistoryBarChart(
    snapshots: List<DailyGoalSnapshotEntity>,
    fallbackGoalMl: Int,
    daysCount: Int,
    modifier: Modifier = Modifier,
    unitSystem: UnitSystem = UnitSystem.METRIC
) {
    val today = LocalDate.now()
    val byDate = remember(snapshots) { snapshots.associateBy { it.localDate } }
    val series = remember(snapshots, fallbackGoalMl, daysCount, today) {
        (daysCount - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val snap = byDate[date.toString()]
            ChartBarPoint(
                date = date,
                dayLabel = date.dayOfMonth.toString(),
                achievedMl = snap?.achievedMl ?: 0,
                targetMl = snap?.targetMl ?: fallbackGoalMl
            )
        }
    }

    var selectedIndex by remember(daysCount) { mutableIntStateOf(series.lastIndex.coerceAtLeast(0)) }
    val safeSelectedIndex = selectedIndex.coerceIn(0, (series.size - 1).coerceAtLeast(0))
    val selectedPoint = series.getOrNull(safeSelectedIndex)
    val haptics = LocalHapticFeedback.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    val maxVal = max(
        fallbackGoalMl,
        series.maxOfOrNull { max(it.achievedMl, it.targetMl) } ?: fallbackGoalMl
    ).coerceAtLeast(1000)

    val barColor = MaterialTheme.colorScheme.primary
    val metColor = MaterialTheme.colorScheme.secondary
    val goalLineColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedBorderColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (selectedPoint != null) {
            val pct = if (selectedPoint.targetMl > 0) {
                ((selectedPoint.achievedMl * 100f) / selectedPoint.targetMl).roundToInt()
            } else {
                0
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPoint.date.format(dateFormatter),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (selectedPoint.achievedMl == 0) {
                            stringResource(R.string.no_intake_logged)
                        } else {
                            "${HydrationCalculator.formatVolume(selectedPoint.achievedMl, unitSystem)} / ${HydrationCalculator.formatVolume(selectedPoint.targetMl, unitSystem)} ($pct%)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .pointerInput(series) {
                    detectTapGestures { offset ->
                        val count = series.size.coerceAtLeast(1)
                        val gap = if (count > 10) 4.dp.toPx() else 10.dp.toPx()
                        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
                        val slot = barWidth + gap
                        val tapped = (offset.x / slot).toInt().coerceIn(0, count - 1)
                        if (tapped != selectedIndex) {
                            selectedIndex = tapped
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
        ) {
            val count = series.size.coerceAtLeast(1)
            val gap = if (count > 10) 4.dp.toPx() else 10.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val chartHeight = size.height - 8.dp.toPx()

            val goalRatio = (fallbackGoalMl.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val goalY = chartHeight * (1f - goalRatio)
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            series.forEachIndexed { index, point ->
                val left = index * (barWidth + gap)
                val isSelected = index == safeSelectedIndex
                drawRoundRect(
                    color = trackColor.copy(alpha = if (isSelected) 0.7f else 0.35f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                val ratio = (point.achievedMl.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barHeight = chartHeight * ratio
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = if (point.achievedMl >= point.targetMl) metColor else barColor,
                        topLeft = Offset(left, chartHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (isSelected) {
                    drawRoundRect(
                        color = selectedBorderColor.copy(alpha = 0.7f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        if (daysCount <= 10) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                series.forEachIndexed { index, point ->
                    Text(
                        text = point.dayLabel,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (index == safeSelectedIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (index == safeSelectedIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = 5
                series.forEachIndexed { index, point ->
                    if (index % step == 0 || index == series.lastIndex) {
                        Text(
                            text = point.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.target_line_label, HydrationCalculator.formatVolume(fallbackGoalMl, unitSystem)),
                style = MaterialTheme.typography.labelSmall,
                color = goalLineColor
            )
            Text(
                text = stringResource(R.string.tap_chart_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class HeatmapCell(
    val date: LocalDate,
    val dayNum: Int,
    val achievedMl: Int,
    val targetMl: Int,
    val ratio: Float
)

@Composable
fun MonthlyGoalHeatmap(
    snapshots: List<DailyGoalSnapshotEntity>,
    modifier: Modifier = Modifier,
    fallbackGoalMl: Int = 2500,
    unitSystem: UnitSystem = UnitSystem.METRIC
) {
    val today = LocalDate.now()
    val byDate = remember(snapshots) { snapshots.associateBy { it.localDate } }
    val cells = remember(snapshots, fallbackGoalMl, today) {
        (27 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val snap = byDate[date.toString()]
            val achieved = snap?.achievedMl ?: 0
            val target = snap?.targetMl ?: fallbackGoalMl
            val ratio = if (target > 0) (achieved.toFloat() / target.toFloat()).coerceIn(0f, 1.2f) else 0f
            HeatmapCell(date, date.dayOfMonth, achieved, target, ratio)
        }
    }

    var selectedIndex by remember { mutableIntStateOf(cells.lastIndex) }
    val safeSelected = selectedIndex.coerceIn(0, cells.lastIndex)
    val selectedCell = cells[safeSelected]
    val haptics = LocalHapticFeedback.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    val primary = MaterialTheme.colorScheme.primary
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val selectedBorder = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cells.chunked(7).forEachIndexed { rowIdx, weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekRow.forEachIndexed { colIdx, cell ->
                    val cellIdx = rowIdx * 7 + colIdx
                    val isSelected = cellIdx == safeSelected
                    val cellColor: Color = when {
                        cell.ratio >= 1.0f -> primary
                        cell.ratio >= 0.65f -> primary.copy(alpha = 0.65f)
                        cell.ratio > 0f -> primary.copy(alpha = 0.30f)
                        else -> surfaceVar.copy(alpha = 0.5f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cellColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, selectedBorder, RoundedCornerShape(8.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                selectedIndex = cellIdx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cell.dayNum.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (cell.ratio >= 0.65f) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val pct = if (selectedCell.targetMl > 0) {
            ((selectedCell.achievedMl * 100f) / selectedCell.targetMl).roundToInt()
        } else {
            0
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCell.date.format(dateFormatter),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (selectedCell.achievedMl == 0) {
                        stringResource(R.string.no_intake_logged)
                    } else {
                        "${HydrationCalculator.formatVolume(selectedCell.achievedMl, unitSystem)} / ${HydrationCalculator.formatVolume(selectedCell.targetMl, unitSystem)} ($pct%)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedCell.ratio >= 1f) primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
