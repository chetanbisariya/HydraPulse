package com.chetanbisariya.hydrapulse.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterLogDao {
    @Query("SELECT * FROM water_logs WHERE localDate = :date ORDER BY timestampEpochMs DESC")
    fun observeLogsForDate(date: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(effectiveMl), 0) FROM water_logs WHERE localDate = :date")
    fun observeEffectiveTotalForDate(date: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(effectiveMl), 0) FROM water_logs WHERE localDate = :date")
    suspend fun getEffectiveTotalForDate(date: String): Int

    @Query("SELECT * FROM water_logs WHERE localDate BETWEEN :startDate AND :endDate ORDER BY timestampEpochMs ASC")
    fun observeLogsInRange(startDate: String, endDate: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY timestampEpochMs ASC")
    suspend fun getAllLogs(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<WaterLogEntity>)

    @Delete
    suspend fun deleteLog(log: WaterLogEntity)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM water_logs")
    suspend fun clearAll()
}

@Dao
interface CustomContainerDao {
    @Query("SELECT * FROM custom_containers ORDER BY sortOrder ASC, id ASC")
    fun observeContainers(): Flow<List<CustomContainerEntity>>

    @Query("SELECT * FROM custom_containers ORDER BY sortOrder ASC, id ASC")
    suspend fun getContainers(): List<CustomContainerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContainer(container: CustomContainerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContainers(containers: List<CustomContainerEntity>)

    @Update
    suspend fun updateContainer(container: CustomContainerEntity)

    @Delete
    suspend fun deleteContainer(container: CustomContainerEntity)

    @Query("DELETE FROM custom_containers")
    suspend fun clearAll()
}

@Dao
interface DailyGoalSnapshotDao {
    @Query("SELECT * FROM daily_goal_snapshots WHERE localDate BETWEEN :startDate AND :endDate ORDER BY localDate ASC")
    fun observeSnapshotsInRange(startDate: String, endDate: String): Flow<List<DailyGoalSnapshotEntity>>

    @Query("SELECT * FROM daily_goal_snapshots ORDER BY localDate DESC")
    fun observeAllSnapshotsDesc(): Flow<List<DailyGoalSnapshotEntity>>

    @Query("SELECT * FROM daily_goal_snapshots ORDER BY localDate ASC")
    suspend fun getAllSnapshots(): List<DailyGoalSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: DailyGoalSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<DailyGoalSnapshotEntity>)

    @Query("DELETE FROM daily_goal_snapshots")
    suspend fun clearAll()
}
