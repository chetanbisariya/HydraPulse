package com.chetanbisariya.hydrapulse.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.domain.model.ReminderMode
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.reminder.NotificationHelper
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraUiState

private sealed interface ReminderTimeDialogTarget {
    data object WakeTime : ReminderTimeDialogTarget
    data object SleepTime : ReminderTimeDialogTarget
    data object AddCustomSlot : ReminderTimeDialogTarget
    data class EditCustomSlot(val oldSlot: String) : ReminderTimeDialogTarget
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    uiState: HydraUiState,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val settings = uiState.reminderSettings
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var activeTimeDialog by remember { mutableStateOf<ReminderTimeDialogTarget?>(null) }
    val minOneSlotMsg = stringResource(R.string.min_one_slot_required)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.notification_permission_needed),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text(stringResource(R.string.grant_permission))
                        }
                    }
                }
            }
        }

        if (!uiState.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.exact_alarm_fallback_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }) {
                            Text(stringResource(R.string.open_alarm_settings))
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.enable_reminders_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (settings.enabled && uiState.nextReminderTimeFormatted != null) {
                                Text(
                                    text = stringResource(R.string.next_reminder_at, uiState.nextReminderTimeFormatted),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateReminders { it.copy(enabled = enabled) }
                            }
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.mode == ReminderMode.INTERVAL,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateReminders { it.copy(mode = ReminderMode.INTERVAL) }
                            },
                            label = { Text(stringResource(R.string.mode_interval)) }
                        )
                        FilterChip(
                            selected = settings.mode == ReminderMode.CUSTOM_TIMES,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateReminders { it.copy(mode = ReminderMode.CUSTOM_TIMES) }
                            },
                            label = { Text(stringResource(R.string.mode_custom_times)) }
                        )
                    }
                }
            }
        }

        if (settings.mode == ReminderMode.INTERVAL) {
            item {
                val wakeTotalMin = settings.wakeHour * 60 + settings.wakeMinute
                var sleepTotalMin = settings.sleepHour * 60 + settings.sleepMinute
                if (sleepTotalMin <= wakeTotalMin) sleepTotalMin += 24 * 60
                val approxCount = ((sleepTotalMin - wakeTotalMin) / settings.intervalMinutes.coerceAtLeast(15)) + 1

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.interval_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 45, 60, 90, 120).forEach { mins ->
                                FilterChip(
                                    selected = settings.intervalMinutes == mins,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateReminders { it.copy(intervalMinutes = mins) }
                                    },
                                    label = { Text("$mins min") }
                                )
                            }
                        }

                        Text(stringResource(R.string.active_hours_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.wake_time), fontWeight = FontWeight.Medium)
                            FilledTonalButton(onClick = { activeTimeDialog = ReminderTimeDialogTarget.WakeTime }) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("%02d:%02d".format(settings.wakeHour, settings.wakeMinute))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.sleep_time), fontWeight = FontWeight.Medium)
                            FilledTonalButton(onClick = { activeTimeDialog = ReminderTimeDialogTarget.SleepTime }) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("%02d:%02d".format(settings.sleepHour, settings.sleepMinute))
                            }
                        }
                        Text(
                            text = stringResource(R.string.reminders_per_day_preview, approxCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.mode_custom_times), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { activeTimeDialog = ReminderTimeDialogTarget.AddCustomSlot }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text(stringResource(R.string.add))
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            settings.customTimes.forEach { slot ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        activeTimeDialog = ReminderTimeDialogTarget.EditCustomSlot(slot)
                                    },
                                    label = { Text(slot) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                if (settings.customTimes.size > 1) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onUpdateReminders { it.copy(customTimes = it.customTimes - slot) }
                                                } else {
                                                    onShowMessage(minOneSlotMsg)
                                                }
                                            },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = stringResource(R.string.remove),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val plan = uiState.aiReminderPlan
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            text = stringResource(R.string.ai_cadence_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = plan.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUpdateReminders {
                                    it.copy(
                                        enabled = true,
                                        mode = ReminderMode.INTERVAL,
                                        intervalMinutes = plan.recommendedIntervalMinutes
                                    )
                                }
                                onShowMessage("Applied ${plan.recommendedIntervalMinutes}-min AI cadence")
                            }
                        ) {
                            Text(stringResource(R.string.ai_apply_interval, plan.recommendedIntervalMinutes))
                        }
                        if (plan.recommendedCustomTimes.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onUpdateReminders {
                                        it.copy(
                                            enabled = true,
                                            mode = ReminderMode.CUSTOM_TIMES,
                                            customTimes = plan.recommendedCustomTimes
                                        )
                                    }
                                    onShowMessage("Applied ${plan.recommendedCustomTimes.size} AI smart times")
                                }
                            ) {
                                Text(stringResource(R.string.ai_apply_smart_slots))
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.pause_when_goal_met), modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.pauseWhenGoalMet,
                            onCheckedChange = { v -> onUpdateReminders { it.copy(pauseWhenGoalMet = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.sound_enabled))
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = { v -> onUpdateReminders { it.copy(soundEnabled = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.vibration_enabled))
                        Switch(
                            checked = settings.vibrationEnabled,
                            onCheckedChange = { v -> onUpdateReminders { it.copy(vibrationEnabled = v) } }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSendTestNotification()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.send_test_notification))
                    }
                }
            }
        }
    }

    val dialogTarget = activeTimeDialog
    if (dialogTarget != null) {
        val (initHour, initMin) = when (dialogTarget) {
            ReminderTimeDialogTarget.WakeTime -> settings.wakeHour to settings.wakeMinute
            ReminderTimeDialogTarget.SleepTime -> settings.sleepHour to settings.sleepMinute
            ReminderTimeDialogTarget.AddCustomSlot -> 11 to 30
            is ReminderTimeDialogTarget.EditCustomSlot -> {
                val parts = dialogTarget.oldSlot.split(":")
                val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 11
                val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30
                h to m
            }
        }
        val pickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMin,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { activeTimeDialog = null },
            title = {
                Text(
                    when (dialogTarget) {
                        ReminderTimeDialogTarget.WakeTime -> stringResource(R.string.wake_time)
                        ReminderTimeDialogTarget.SleepTime -> stringResource(R.string.sleep_time)
                        ReminderTimeDialogTarget.AddCustomSlot -> stringResource(R.string.add_custom_time)
                        is ReminderTimeDialogTarget.EditCustomSlot -> stringResource(R.string.edit_time)
                    }
                )
            },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val h = pickerState.hour
                        val m = pickerState.minute
                        val formatted = "%02d:%02d".format(h, m)
                        when (dialogTarget) {
                            ReminderTimeDialogTarget.WakeTime -> {
                                onUpdateReminders { it.copy(wakeHour = h, wakeMinute = m) }
                            }
                            ReminderTimeDialogTarget.SleepTime -> {
                                onUpdateReminders { it.copy(sleepHour = h, sleepMinute = m) }
                            }
                            ReminderTimeDialogTarget.AddCustomSlot -> {
                                onUpdateReminders {
                                    it.copy(customTimes = (it.customTimes + formatted).distinct().sorted())
                                }
                            }
                            is ReminderTimeDialogTarget.EditCustomSlot -> {
                                onUpdateReminders {
                                    val updatedList = (it.customTimes - dialogTarget.oldSlot + formatted)
                                        .distinct()
                                        .sorted()
                                    it.copy(customTimes = updatedList)
                                }
                            }
                        }
                        activeTimeDialog = null
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimeDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
