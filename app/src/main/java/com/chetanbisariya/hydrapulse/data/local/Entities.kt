package com.chetanbisariya.hydrapulse.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampEpochMs: Long,
    val localDate: String, // YYYY-MM-DD
    val beverageType: String,
    val rawMl: Int,
    val effectiveMl: Int,
    val containerName: String
)

@Entity(tableName = "custom_containers")
data class CustomContainerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val volumeMl: Int,
    val iconKey: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "daily_goal_snapshots")
data class DailyGoalSnapshotEntity(
    @PrimaryKey val localDate: String, // YYYY-MM-DD
    val targetMl: Int,
    val achievedMl: Int,
    val goalMet: Boolean
)
