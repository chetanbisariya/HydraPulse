package com.chetanbisariya.hydrapulse.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import com.chetanbisariya.hydrapulse.R
import com.chetanbisariya.hydrapulse.data.local.CustomContainerEntity
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.domain.ai.HydrationCoachEngine
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.HydraAiAction
import com.chetanbisariya.hydrapulse.domain.model.HydraAiMessage
import com.chetanbisariya.hydrapulse.domain.model.HydrationBreakdown
import com.chetanbisariya.hydrapulse.domain.model.HydrationPacingForecast
import com.chetanbisariya.hydrapulse.domain.model.HydrationPatternInsights
import com.chetanbisariya.hydrapulse.domain.model.ReminderMode
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.SmartReminderRecommendation
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import com.chetanbisariya.hydrapulse.reminder.NotificationHelper
import com.chetanbisariya.hydrapulse.reminder.ReminderScheduleLogic
import com.chetanbisariya.hydrapulse.widget.HydrationGlanceWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong

data class HydraUiState(
    val profile: UserHydrationProfile = UserHydrationProfile(),
    val breakdown: HydrationBreakdown = HydrationCalculator.calculate(UserHydrationProfile()),
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val todayLogs: List<WaterLogEntity> = emptyList(),
    val todayEffectiveMl: Int = 0,
    val containers: List<CustomContainerEntity> = emptyList(),
    val last30Snapshots: List<DailyGoalSnapshotEntity> = emptyList(),
    val last30Logs: List<WaterLogEntity> = emptyList(),
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val nextReminderTimeFormatted: String? = null,
    val isStepSensorAvailable: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val statusMessage: String? = null,
    val aiForecast: HydrationPacingForecast = HydrationPacingForecast(),
    val aiPatterns: HydrationPatternInsights = HydrationPatternInsights(),
    val aiReminderPlan: SmartReminderRecommendation = SmartReminderRecommendation()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HydraPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HydraPulseApplication
    private val repo = app.container.hydrationRepository
    private val scheduler = app.container.reminderScheduler
    private val backupManager = app.container.backupManager
    private val stepReader = app.container.stepSensorReader

    private val statusFlow = MutableStateFlow<String?>(null)
    private val aiMessagesFlow = MutableStateFlow<List<HydraAiMessage>>(emptyList())
    val aiMessages: StateFlow<List<HydraAiMessage>> = aiMessagesFlow.asStateFlow()
    private val aiMsgIdCounter = AtomicLong(1L)
    private val currentDateFlow = MutableStateFlow(LocalDate.now())
    private val resumePulseFlow = MutableStateFlow(0)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    init {
        viewModelScope.launch {
            repo.ensureDefaultContainers()
            repo.syncTodaySnapshot()
            val settings = repo.getReminderSettings()
            if (settings.enabled) {
                scheduler.scheduleNext(settings)
            }
        }
    }

    fun onAppResume() {
        val nowDate = LocalDate.now()
        if (currentDateFlow.value != nowDate) {
            currentDateFlow.value = nowDate
            viewModelScope.launch {
                repo.syncTodaySnapshot()
            }
        }
        resumePulseFlow.value = resumePulseFlow.value + 1
    }

    private val todayLogsFlow = currentDateFlow.flatMapLatest { date ->
        repo.observeLogsForDate(date)
    }

    private val todayEffectiveFlow = currentDateFlow.flatMapLatest { date ->
        repo.observeEffectiveTotalForDate(date)
    }

    private val last30SnapshotsFlow = currentDateFlow.flatMapLatest { date ->
        repo.observeSnapshotsForLastDays(30, date)
    }

    private val last30LogsFlow = currentDateFlow.flatMapLatest { date ->
        repo.observeLogsForLastDays(30, date)
    }

    private val coreFlow = combine(
        repo.profileFlow,
        repo.reminderSettingsFlow,
        todayLogsFlow,
        todayEffectiveFlow,
        repo.containersFlow
    ) { profile, reminders, logs, totalMl, containers ->
        CoreBundle(profile, reminders, logs, totalMl, containers)
    }

    private val metaFlow = combine(
        last30SnapshotsFlow,
        last30LogsFlow,
        repo.allSnapshotsDescFlow,
        statusFlow,
        resumePulseFlow
    ) { snapshots30, logs30, allSnapshots, status, _ ->
        MetaBundle(snapshots30, logs30, allSnapshots, status)
    }

    val uiState: StateFlow<HydraUiState> = combine(
        coreFlow,
        metaFlow
    ) { core, meta ->
        val breakdown = HydrationCalculator.calculate(core.profile)
        val nextEpoch = ReminderScheduleLogic.computeNextTriggerEpochMs(
            settings = core.reminders,
            now = LocalDateTime.now()
        )
        val nextLabel = nextEpoch?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
                .format(timeFormatter)
        }
        val (currentStreak, bestStreak) = computeStreaks(meta.allSnapshots)
        val now = LocalDateTime.now()
        val aiForecast = HydrationCoachEngine.buildPacingForecast(
            profile = core.profile,
            targetMl = breakdown.finalTargetMl,
            todayEffectiveMl = core.totalMl,
            todayLogs = core.logs,
            containers = core.containers,
            reminderSettings = core.reminders,
            now = now
        )
        val aiPatterns = HydrationCoachEngine.analyzePatterns(
            last30Logs = meta.logs30,
            last30Snapshots = meta.snapshots30,
            reminderSettings = core.reminders
        )
        val aiReminderPlan = HydrationCoachEngine.recommendReminderSchedule(
            targetMl = breakdown.finalTargetMl,
            containers = core.containers,
            reminderSettings = core.reminders,
            patterns = aiPatterns,
            unitSystem = core.profile.unitSystem
        )

        HydraUiState(
            profile = core.profile,
            breakdown = breakdown,
            reminderSettings = core.reminders,
            todayLogs = core.logs,
            todayEffectiveMl = core.totalMl,
            containers = core.containers,
            last30Snapshots = meta.snapshots30,
            last30Logs = meta.logs30,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            nextReminderTimeFormatted = nextLabel,
            isStepSensorAvailable = stepReader.isHardwareSupported,
            canScheduleExactAlarms = scheduler.canScheduleExactAlarms(),
            statusMessage = meta.status,
            aiForecast = aiForecast,
            aiPatterns = aiPatterns,
            aiReminderPlan = aiReminderPlan
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HydraUiState(
            isStepSensorAvailable = stepReader.isHardwareSupported,
            canScheduleExactAlarms = scheduler.canScheduleExactAlarms()
        )
    )

    fun logDrink(rawMl: Int, beverageType: BeverageType, containerName: String) {
        viewModelScope.launch {
            repo.logDrink(rawMl, beverageType, containerName)
            HydrationGlanceWidget().updateAll(app)
        }
    }

    fun deleteLog(log: WaterLogEntity) {
        viewModelScope.launch {
            repo.deleteLog(log)
            HydrationGlanceWidget().updateAll(app)
        }
    }

    fun restoreLog(log: WaterLogEntity) {
        viewModelScope.launch {
            repo.restoreLog(log)
            HydrationGlanceWidget().updateAll(app)
        }
    }

    fun updateProfile(transform: (UserHydrationProfile) -> UserHydrationProfile) {
        viewModelScope.launch {
            val updated = transform(uiState.value.profile)
            repo.saveProfile(updated)
            HydrationGlanceWidget().updateAll(app)
        }
    }

    fun resetCalculatorDefaults() {
        updateProfile { current ->
            UserHydrationProfile(
                unitSystem = current.unitSystem,
                themeMode = current.themeMode,
                dynamicColor = current.dynamicColor,
                appLocaleTag = current.appLocaleTag
            )
        }
    }

    fun refreshLocalSteps() {
        viewModelScope.launch {
            val steps = stepReader.readCurrentCounterOrNull()
            if (steps != null) {
                updateProfile { it.copy(dailyStepsObserved = steps) }
            }
        }
    }

    fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch {
            val updated = transform(uiState.value.reminderSettings)
            repo.saveReminderSettings(updated)
            if (updated.enabled) {
                scheduler.scheduleNext(updated)
            } else {
                scheduler.cancelAll()
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val state = uiState.value
            val sent = NotificationHelper.showHydrationReminder(
                context = app,
                achievedMl = state.todayEffectiveMl,
                targetMl = state.breakdown.finalTargetMl,
                unitSystem = state.profile.unitSystem,
                settings = state.reminderSettings,
                isTest = true
            )
            statusFlow.value = if (sent) {
                app.getString(R.string.test_notification_sent)
            } else {
                app.getString(R.string.notification_permission_needed)
            }
        }
    }

    fun showStatusMessage(message: String) {
        statusFlow.value = message
    }

    fun addCustomContainer(name: String, volumeMl: Int) {
        viewModelScope.launch {
            repo.addContainer(name, volumeMl, "custom")
        }
    }

    fun updateCustomContainer(container: CustomContainerEntity, name: String, volumeMl: Int) {
        viewModelScope.launch {
            repo.updateContainer(container, name, volumeMl)
        }
    }

    fun deleteCustomContainer(container: CustomContainerEntity) {
        viewModelScope.launch {
            repo.deleteContainer(container)
        }
    }

    fun setAppLocale(localeTag: String) {
        viewModelScope.launch {
            updateProfile { it.copy(appLocaleTag = localeTag) }
            val localeList = if (localeTag.isBlank()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(localeTag)
            }
            AppCompatDelegate.setApplicationLocales(localeList)
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportToJson(uri)
            statusFlow.value = res.fold(
                onSuccess = { count -> "Exported $count logs to JSON" },
                onFailure = { err -> "Export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportToCsv(uri)
            statusFlow.value = res.fold(
                onSuccess = { count -> "Exported $count logs to CSV" },
                onFailure = { err -> "Export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.importFromJson(uri)
            statusFlow.value = res.fold(
                onSuccess = { count -> "Imported $count logs" },
                onFailure = { err -> "Import failed: ${err.localizedMessage}" }
            )
            HydrationGlanceWidget().updateAll(app)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllLocalData()
            scheduler.cancelAll()
            HydrationGlanceWidget().updateAll(app)
            statusFlow.value = "All local data cleared"
        }
    }

    fun consumeStatusMessage() {
        statusFlow.value = null
    }

    fun openAiCoach() {
        if (aiMessagesFlow.value.isNotEmpty()) return
        resetAiCoach()
    }

    fun resetAiCoach() {
        val state = uiState.value
        val (welcomeText, welcomeAction) = HydrationCoachEngine.respondToQuery(
            query = "pace check",
            profile = state.profile,
            targetMl = state.breakdown.finalTargetMl,
            todayEffectiveMl = state.todayEffectiveMl,
            todayLogs = state.todayLogs,
            containers = state.containers,
            reminderSettings = state.reminderSettings,
            forecast = state.aiForecast,
            patterns = state.aiPatterns,
            smartReminder = state.aiReminderPlan
        )
        aiMessagesFlow.value = listOf(
            HydraAiMessage(
                id = aiMsgIdCounter.getAndIncrement(),
                isFromUser = false,
                text = "Hi! I'm HydraAI, your offline hydration coach. $welcomeText",
                action = welcomeAction
            )
        )
    }

    fun askHydraAi(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return

        val state = uiState.value
        val userMsg = HydraAiMessage(
            id = aiMsgIdCounter.getAndIncrement(),
            isFromUser = true,
            text = trimmed
        )

        val parsedLog = HydrationCoachEngine.parseNaturalDrinkCommand(
            normalizedQuery = trimmed.lowercase(),
            containers = state.containers,
            unitSystem = state.profile.unitSystem
        )

        if (parsedLog != null) {
            val (rawMl, bev, containerName) = parsedLog
            viewModelScope.launch {
                repo.logDrink(rawMl, bev, containerName)
                HydrationGlanceWidget().updateAll(app)
                val unitSystem = state.profile.unitSystem
                val effectiveMl = HydrationCalculator.effectiveHydrationMl(rawMl, bev)
                val rawLabel = HydrationCalculator.formatVolume(rawMl, unitSystem)
                val effLabel = HydrationCalculator.formatVolume(effectiveMl, unitSystem)
                val aiMsg = HydraAiMessage(
                    id = aiMsgIdCounter.getAndIncrement(),
                    isFromUser = false,
                    text = "Logged $rawLabel via $containerName ($effLabel effective hydration).",
                    action = HydraAiAction.LogDrink(
                        rawMl = rawMl,
                        beverageType = bev,
                        containerName = containerName,
                        label = "Log another $rawLabel"
                    )
                )
                aiMessagesFlow.value = aiMessagesFlow.value + userMsg + aiMsg
            }
            return
        }

        val (reply, action) = HydrationCoachEngine.respondToQuery(
            query = trimmed,
            profile = state.profile,
            targetMl = state.breakdown.finalTargetMl,
            todayEffectiveMl = state.todayEffectiveMl,
            todayLogs = state.todayLogs,
            containers = state.containers,
            reminderSettings = state.reminderSettings,
            forecast = state.aiForecast,
            patterns = state.aiPatterns,
            smartReminder = state.aiReminderPlan
        )
        val aiMsg = HydraAiMessage(
            id = aiMsgIdCounter.getAndIncrement(),
            isFromUser = false,
            text = reply,
            action = action
        )
        aiMessagesFlow.value = aiMessagesFlow.value + userMsg + aiMsg
    }

    fun executeAiAction(action: HydraAiAction) {
        when (action) {
            is HydraAiAction.LogDrink -> {
                logDrink(action.rawMl, action.beverageType, action.containerName)
                val vol = HydrationCalculator.formatVolume(action.rawMl, uiState.value.profile.unitSystem)
                statusFlow.value = "HydraAI logged ${action.containerName} ($vol)"
            }
            is HydraAiAction.ApplySmartInterval -> {
                updateReminders {
                    it.copy(
                        enabled = true,
                        mode = ReminderMode.INTERVAL,
                        intervalMinutes = action.intervalMinutes
                    )
                }
                statusFlow.value = "Applied ${action.intervalMinutes}-min AI reminder cadence"
            }
            is HydraAiAction.ApplySmartCustomTimes -> {
                updateReminders {
                    it.copy(
                        enabled = true,
                        mode = ReminderMode.CUSTOM_TIMES,
                        customTimes = action.customTimes
                    )
                }
                statusFlow.value = "Applied AI smart custom reminder times"
            }
            HydraAiAction.OpenCalculator -> Unit
        }
    }

    private fun computeStreaks(snapshotsDesc: List<DailyGoalSnapshotEntity>): Pair<Int, Int> {
        if (snapshotsDesc.isEmpty()) return 0 to 0
        val metDates = snapshotsDesc.filter { it.goalMet }
            .mapNotNull { runCatching { LocalDate.parse(it.localDate) }.getOrNull() }
            .toSet()
        if (metDates.isEmpty()) return 0 to 0

        var current = 0
        var cursor = LocalDate.now()
        if (cursor !in metDates) {
            cursor = cursor.minusDays(1)
        }
        while (cursor in metDates) {
            current++
            cursor = cursor.minusDays(1)
        }

        val sorted = metDates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return current to best
    }

    private data class CoreBundle(
        val profile: UserHydrationProfile,
        val reminders: ReminderSettings,
        val logs: List<WaterLogEntity>,
        val totalMl: Int,
        val containers: List<CustomContainerEntity>
    )

    private data class MetaBundle(
        val snapshots30: List<DailyGoalSnapshotEntity>,
        val logs30: List<WaterLogEntity>,
        val allSnapshots: List<DailyGoalSnapshotEntity>,
        val status: String?
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HydraPulseViewModel(application) as T
                }
            }
    }
}
