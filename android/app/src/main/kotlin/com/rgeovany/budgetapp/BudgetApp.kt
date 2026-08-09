package com.rgeovany.budgetapp

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.rgeovany.budgetapp.data.local.SettingsStore
import com.rgeovany.budgetapp.data.repository.BudgetRepository
import com.rgeovany.budgetapp.di.ApplicationScope
import com.rgeovany.budgetapp.work.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BudgetApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var repository: BudgetRepository

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { repository.seedDefaultsIfNeeded() }
        SyncScheduler.schedule(this, settingsStore.syncIntervalHours)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
