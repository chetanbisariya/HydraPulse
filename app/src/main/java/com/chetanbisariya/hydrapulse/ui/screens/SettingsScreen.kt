package com.chetanbisariya.hydrapulse.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.data.local.CustomContainerEntity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.ThemeMode
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraUiState
import java.util.Locale

private val SUPPORTED_LOCALES = listOf(
    "" to null,
    "en" to "English",
    "hi" to "हिन्दी",
    "ta" to "தமிழ்",
    "te" to "తెలుగు",
    "kn" to "ಕನ್ನಡ",
    "ml" to "മലയാളം",
    "bn" to "বাংলা",
    "mr" to "मराठी",
    "gu" to "ગુજરાતી",
    "es" to "Español",
    "fr" to "Français",
    "de" to "Deutsch",
    "ar" to "العربية"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: HydraUiState,
    onUpdateProfile: ((UserHydrationProfile) -> UserHydrationProfile) -> Unit,
    onSetLocale: (String) -> Unit,
    onAddContainer: (String, Int) -> Unit,
    onUpdateContainer: (CustomContainerEntity, String, Int) -> Unit = { _, _, _ -> },
    onDeleteContainer: (CustomContainerEntity) -> Unit,
    onExportJson: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    val unitSystem = profile.unitSystem
    val haptics = LocalHapticFeedback.current

    var showContainerDialog by remember { mutableStateOf(false) }
    var editingContainer by remember { mutableStateOf<CustomContainerEntity?>(null) }
    var containerNameInput by remember { mutableStateOf("") }
    var containerVolumeInput by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val openAddContainerDialog = {
        editingContainer = null
        containerNameInput = ""
        containerVolumeInput = if (unitSystem == UnitSystem.METRIC) "300" else "10.0"
        showContainerDialog = true
    }

    val openEditContainerDialog: (CustomContainerEntity) -> Unit = { container ->
        editingContainer = container
        containerNameInput = container.name
        containerVolumeInput = if (unitSystem == UnitSystem.METRIC) {
            container.volumeMl.toString()
        } else {
            String.format(Locale.US, "%.1f", HydrationCalculator.mlToFlOz(container.volumeMl))
        }
        showContainerDialog = true
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportJson(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsv(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportJson(uri) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.units_theme_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = unitSystem == UnitSystem.METRIC,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateProfile { it.copy(unitSystem = UnitSystem.METRIC) }
                            },
                            label = { Text(stringResource(R.string.unit_metric)) }
                        )
                        FilterChip(
                            selected = unitSystem == UnitSystem.IMPERIAL,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateProfile { it.copy(unitSystem = UnitSystem.IMPERIAL) }
                            },
                            label = { Text(stringResource(R.string.unit_imperial)) }
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = profile.themeMode == mode,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateProfile { it.copy(themeMode = mode) }
                                },
                                label = { Text(themeModeLabel(mode)) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.dynamic_color_label))
                        Switch(
                            checked = profile.dynamicColor,
                            onCheckedChange = { v -> onUpdateProfile { it.copy(dynamicColor = v) } }
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SUPPORTED_LOCALES.forEach { (tag, nativeLabel) ->
                            FilterChip(
                                selected = profile.appLocaleTag == tag,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetLocale(tag)
                                },
                                label = { Text(nativeLabel ?: stringResource(R.string.locale_system)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.containers_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = openAddContainerDialog) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text(stringResource(R.string.add))
                        }
                    }
                    uiState.containers.forEach { container ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openEditContainerDialog(container) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${container.name} (${HydrationCalculator.formatVolume(container.volumeMl, unitSystem)})",
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(onClick = { openEditContainerDialog(container) }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                                }
                                if (uiState.containers.size > 1) {
                                    IconButton(onClick = { onDeleteContainer(container) }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.local_backup_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { exportJsonLauncher.launch("hydrapulse_backup.json") }) {
                            Text(stringResource(R.string.export_json))
                        }
                        OutlinedButton(onClick = { exportCsvLauncher.launch("hydrapulse_logs.csv") }) {
                            Text(stringResource(R.string.export_csv))
                        }
                        OutlinedButton(onClick = {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                        }) {
                            Text(stringResource(R.string.import_json))
                        }
                    }
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.clear_all_data))
                    }
                }
            }
        }
    }

    if (showContainerDialog) {
        val parsedMl = if (unitSystem == UnitSystem.METRIC) {
            containerVolumeInput.toIntOrNull()
        } else {
            containerVolumeInput.toDoubleOrNull()?.let { HydrationCalculator.flOzToMl(it) }
        }
        val isNameValid = containerNameInput.trim().isNotEmpty()
        val isVolValid = parsedMl != null && parsedMl in 25..3000

        AlertDialog(
            onDismissRequest = { showContainerDialog = false },
            title = {
                Text(
                    stringResource(
                        if (editingContainer == null) R.string.add_container_title
                        else R.string.edit_container_title
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = containerNameInput,
                        onValueChange = { containerNameInput = it },
                        label = { Text(stringResource(R.string.container_name_hint)) },
                        singleLine = true,
                        isError = !isNameValid,
                        supportingText = if (!isNameValid) {
                            { Text(stringResource(R.string.invalid_container_name)) }
                        } else {
                            null
                        }
                    )
                    OutlinedTextField(
                        value = containerVolumeInput,
                        onValueChange = { input ->
                            containerVolumeInput = if (unitSystem == UnitSystem.METRIC) {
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
                        isError = !isVolValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (unitSystem == UnitSystem.METRIC) KeyboardType.Number else KeyboardType.Decimal
                        ),
                        supportingText = if (!isVolValid) {
                            {
                                Text(
                                    stringResource(
                                        if (unitSystem == UnitSystem.METRIC) R.string.invalid_container_volume_metric
                                        else R.string.invalid_container_volume_imperial
                                    )
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isNameValid && isVolValid,
                    onClick = {
                        val ml = parsedMl ?: return@TextButton
                        val trimmedName = containerNameInput.trim()
                        val target = editingContainer
                        if (target == null) {
                            onAddContainer(trimmedName, ml)
                        } else {
                            onUpdateContainer(target, trimmedName, ml)
                        }
                        showContainerDialog = false
                    }
                ) {
                    Text(
                        stringResource(
                            if (editingContainer == null) R.string.add
                            else R.string.save
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showContainerDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.clear_all_data)) },
            text = { Text(stringResource(R.string.clear_all_data_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    showClearConfirm = false
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
}
