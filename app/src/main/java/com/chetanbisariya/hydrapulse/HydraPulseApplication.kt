package com.chetanbisariya.hydrapulse

import android.app.Application
import com.chetanbisariya.hydrapulse.di.AppContainer
import com.chetanbisariya.hydrapulse.reminder.DailyRolloverWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HydraPulseApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            DailyRolloverWorker.enqueue(this@HydraPulseApplication)
        }
    }
}
