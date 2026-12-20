package com.chetanbisariya.hydrapulse.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.domain.model.HydraAiAction
import com.chetanbisariya.hydrapulse.ui.components.HydraAiCoachSheet
import com.chetanbisariya.hydrapulse.ui.screens.CalculatorScreen
import com.chetanbisariya.hydrapulse.ui.screens.DashboardScreen
import com.chetanbisariya.hydrapulse.ui.screens.HistoryScreen
import com.chetanbisariya.hydrapulse.ui.screens.RemindersScreen
import com.chetanbisariya.hydrapulse.ui.screens.SettingsScreen
import com.chetanbisariya.hydrapulse.ui.theme.HydraPulseTheme
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraPulseViewModel
import kotlinx.coroutines.launch

private enum class HydraRoute(val route: String, val labelRes: Int, val icon: ImageVector) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Default.WaterDrop),
    CALCULATOR("calculator", R.string.nav_calculator, Icons.Default.Calculate),
    REMINDERS("reminders", R.string.nav_reminders, Icons.Default.Notifications),
    HISTORY("history", R.string.nav_history, Icons.Default.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydraPulseApp(viewModel: HydraPulseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val undoLabel = stringResource(R.string.undo)
    val deletedLabel = stringResource(R.string.log_deleted)
    var showAiSheet by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val navigateToRoute: (HydraRoute) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(HydraRoute.DASHBOARD.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    HydraPulseTheme(
        themeMode = uiState.profile.themeMode,
        dynamicColor = uiState.profile.dynamicColor
    ) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: HydraRoute.DASHBOARD.route

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.openAiCoach()
                                showAiSheet = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.ai_coach_title)
                            )
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    HydraRoute.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateToRoute(dest) },
                            icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = HydraRoute.DASHBOARD.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(HydraRoute.DASHBOARD.route) {
                    DashboardScreen(
                        uiState = uiState,
                        onLogDrink = viewModel::logDrink,
                        onDeleteLog = { log ->
                            viewModel.deleteLog(log)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = deletedLabel,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreLog(log)
                                }
                            }
                        },
                        onToggleReminders = {
                            viewModel.updateReminders { it.copy(enabled = !it.enabled) }
                        },
                        onOpenReminders = { navigateToRoute(HydraRoute.REMINDERS) },
                        onOpenCalculator = { navigateToRoute(HydraRoute.CALCULATOR) },
                        onOpenAiCoach = {
                            viewModel.openAiCoach()
                            showAiSheet = true
                        }
                    )
                }
                composable(HydraRoute.CALCULATOR.route) {
                    CalculatorScreen(
                        uiState = uiState,
                        onUpdateProfile = viewModel::updateProfile,
                        onRefreshSteps = viewModel::refreshLocalSteps,
                        onResetDefaults = viewModel::resetCalculatorDefaults
                    )
                }
                composable(HydraRoute.REMINDERS.route) {
                    RemindersScreen(
                        uiState = uiState,
                        onUpdateReminders = viewModel::updateReminders,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onShowMessage = viewModel::showStatusMessage
                    )
                }
                composable(HydraRoute.HISTORY.route) {
                    HistoryScreen(uiState = uiState)
                }
                composable(HydraRoute.SETTINGS.route) {
                    SettingsScreen(
                        uiState = uiState,
                        onUpdateProfile = viewModel::updateProfile,
                        onSetLocale = viewModel::setAppLocale,
                        onAddContainer = viewModel::addCustomContainer,
                        onUpdateContainer = viewModel::updateCustomContainer,
                        onDeleteContainer = viewModel::deleteCustomContainer,
                        onExportJson = viewModel::exportJson,
                        onExportCsv = viewModel::exportCsv,
                        onImportJson = viewModel::importJson,
                        onClearAllData = viewModel::clearAllData
                    )
                }
            }
        }

        if (showAiSheet) {
            HydraAiCoachSheet(
                forecast = uiState.aiForecast,
                messages = aiMessages,
                onSendQuery = viewModel::askHydraAi,
                onExecuteAction = { action ->
                    if (action is HydraAiAction.OpenCalculator) {
                        showAiSheet = false
                        navigateToRoute(HydraRoute.CALCULATOR)
                    } else {
                        viewModel.executeAiAction(action)
                    }
                },
                onResetChat = viewModel::resetAiCoach,
                onDismiss = { showAiSheet = false }
            )
        }
    }
}
