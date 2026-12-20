package com.chetanbisariya.hydrapulse.data.repository

import com.chetanbisariya.hydrapulse.data.local.CustomContainerEntity
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.data.local.HydraPulseDatabase
import com.chetanbisariya.hydrapulse.data.local.UserPreferencesRepository
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class HydrationRepository(
    private val database: HydraPulseDatabase,
    private val preferences: UserPreferencesRepository
) {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayDateString(): String = LocalDate.now().format(dateFormatter)

    val profileFlow: Flow<UserHydrationProfile> = preferences.profileFlow
    val reminderSettingsFlow: Flow<ReminderSettings> = preferences.reminderSettingsFlow
    val containersFlow: Flow<List<CustomContainerEntity>> = database.customContainerDao().observeContainers()
    val allSnapshotsDescFlow: Flow<List<DailyGoalSnapshotEntity>> = database.dailyGoalSnapshotDao().observeAllSnapshotsDesc()

    fun observeTodayLogs(): Flow<List<WaterLogEntity>> =
        observeLogsForDate(LocalDate.now())

    fun observeLogsForDate(date: LocalDate): Flow<List<WaterLogEntity>> =
        database.waterLogDao().observeLogsForDate(date.format(dateFormatter))

    fun observeTodayEffectiveTotal(): Flow<Int> =
        observeEffectiveTotalForDate(LocalDate.now())

    fun observeEffectiveTotalForDate(date: LocalDate): Flow<Int> =
        database.waterLogDao().observeEffectiveTotalForDate(date.format(dateFormatter))

    fun observeLogsForLastDays(days: Int, endDate: LocalDate = LocalDate.now()): Flow<List<WaterLogEntity>> {
        val start = endDate.minusDays((days - 1).coerceAtLeast(0).toLong())
        return database.waterLogDao().observeLogsInRange(
            start.format(dateFormatter),
            endDate.format(dateFormatter)
        )
    }

    fun observeSnapshotsForLastDays(days: Int, endDate: LocalDate = LocalDate.now()): Flow<List<DailyGoalSnapshotEntity>> {
        val start = endDate.minusDays((days - 1).coerceAtLeast(0).toLong())
        return database.dailyGoalSnapshotDao().observeSnapshotsInRange(
            start.format(dateFormatter),
            endDate.format(dateFormatter)
        )
    }

    suspend fun getProfile(): UserHydrationProfile = preferences.getProfile()

    suspend fun getReminderSettings(): ReminderSettings = preferences.getReminderSettings()

    suspend fun saveProfile(profile: UserHydrationProfile) {
        preferences.saveProfile(profile)
        syncTodaySnapshot()
    }

    suspend fun saveReminderSettings(settings: ReminderSettings) {
        preferences.saveReminderSettings(settings)
    }

    suspend fun setSnoozeUntil(epochMs: Long) {
        preferences.setSnoozeUntil(epochMs)
    }

    suspend fun getTodayEffectiveTotal(): Int =
        database.waterLogDao().getEffectiveTotalForDate(todayDateString())

    suspend fun getTodayTargetMl(): Int =
        HydrationCalculator.calculate(preferences.getProfile()).finalTargetMl

    suspend fun logDrink(
        rawMl: Int,
        beverageType: BeverageType,
        containerName: String,
        timestampEpochMs: Long = System.currentTimeMillis()
    ): WaterLogEntity {
        val effectiveMl = HydrationCalculator.effectiveHydrationMl(rawMl, beverageType)
        val today = todayDateString()
        val entity = WaterLogEntity(
            timestampEpochMs = timestampEpochMs,
            localDate = today,
            beverageType = beverageType.name,
            rawMl = rawMl,
            effectiveMl = effectiveMl,
            containerName = containerName
        )
        val insertedId = database.waterLogDao().insertLog(entity)
        syncTodaySnapshot()
        return entity.copy(id = insertedId)
    }

    suspend fun deleteLog(log: WaterLogEntity) {
        database.waterLogDao().deleteLog(log)
        syncTodaySnapshot()
    }

    suspend fun restoreLog(log: WaterLogEntity) {
        database.waterLogDao().insertLog(log)
        syncTodaySnapshot()
    }

    suspend fun syncTodaySnapshot() {
        val today = todayDateString()
        val achieved = database.waterLogDao().getEffectiveTotalForDate(today)
        val target = HydrationCalculator.calculate(preferences.getProfile()).finalTargetMl
        database.dailyGoalSnapshotDao().upsertSnapshot(
            DailyGoalSnapshotEntity(
                localDate = today,
                targetMl = target,
                achievedMl = achieved,
                goalMet = achieved >= target
            )
        )
    }

    suspend fun addContainer(name: String, volumeMl: Int, iconKey: String) {
        val existing = database.customContainerDao().getContainers()
        val clamped = volumeMl.coerceIn(25, 3000)
        database.customContainerDao().insertContainer(
            CustomContainerEntity(
                name = name.trim().ifEmpty { "$clamped mL" },
                volumeMl = clamped,
                iconKey = iconKey,
                isDefault = false,
                sortOrder = existing.size
            )
        )
    }

    suspend fun updateContainer(container: CustomContainerEntity, name: String, volumeMl: Int) {
        val clamped = volumeMl.coerceIn(25, 3000)
        database.customContainerDao().updateContainer(
            container.copy(
                name = name.trim().ifEmpty { "$clamped mL" },
                volumeMl = clamped
            )
        )
    }

    suspend fun deleteContainer(container: CustomContainerEntity) {
        database.customContainerDao().deleteContainer(container)
    }

    suspend fun ensureDefaultContainers() {
        if (database.customContainerDao().getContainers().isEmpty()) {
            database.customContainerDao().insertContainers(HydraPulseDatabase.defaultContainers)
        }
    }

    suspend fun clearAllLocalData() {
        database.waterLogDao().clearAll()
        database.dailyGoalSnapshotDao().clearAll()
        database.customContainerDao().clearAll()
        database.customContainerDao().insertContainers(HydraPulseDatabase.defaultContainers)
        preferences.clearAll()
    }

    suspend fun getAllLogsForExport(): List<WaterLogEntity> = database.waterLogDao().getAllLogs()

    suspend fun getAllSnapshotsForExport(): List<DailyGoalSnapshotEntity> =
        database.dailyGoalSnapshotDao().getAllSnapshots()

    suspend fun importLogs(logs: List<WaterLogEntity>, snapshots: List<DailyGoalSnapshotEntity>) {
        if (logs.isNotEmpty()) database.waterLogDao().insertLogs(logs)
        if (snapshots.isNotEmpty()) database.dailyGoalSnapshotDao().upsertSnapshots(snapshots)
        syncTodaySnapshot()
    }
}
