package com.chetanbisariya.hydrapulse.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        WaterLogEntity::class,
        CustomContainerEntity::class,
        DailyGoalSnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HydraPulseDatabase : RoomDatabase() {
    abstract fun waterLogDao(): WaterLogDao
    abstract fun customContainerDao(): CustomContainerDao
    abstract fun dailyGoalSnapshotDao(): DailyGoalSnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: HydraPulseDatabase? = null

        val defaultContainers = listOf(
            CustomContainerEntity(name = "Sip", volumeMl = 100, iconKey = "sip", isDefault = true, sortOrder = 0),
            CustomContainerEntity(name = "Glass", volumeMl = 250, iconKey = "glass", isDefault = true, sortOrder = 1),
            CustomContainerEntity(name = "Mug", volumeMl = 350, iconKey = "mug", isDefault = true, sortOrder = 2),
            CustomContainerEntity(name = "Bottle", volumeMl = 500, iconKey = "bottle", isDefault = true, sortOrder = 3),
            CustomContainerEntity(name = "Flask", volumeMl = 750, iconKey = "flask", isDefault = true, sortOrder = 4)
        )

        fun getInstance(context: Context): HydraPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HydraPulseDatabase::class.java,
                    "hydrapulse_local.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).customContainerDao().insertContainers(defaultContainers)
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
