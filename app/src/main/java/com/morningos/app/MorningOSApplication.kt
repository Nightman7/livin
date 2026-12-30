package com.morningos.app

import android.app.Application
import com.morningos.app.data.local.MorningOSDatabase
import com.morningos.app.data.prefs.UserPreferencesRepository
import com.morningos.app.data.security.SecureKeyStore
import com.morningos.app.notifications.MorningOSNotifications
import com.morningos.app.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Application) {
    val database: MorningOSDatabase = MorningOSDatabase.getInstance(context)
    val preferences: UserPreferencesRepository = UserPreferencesRepository(context)
    val secureKeys: SecureKeyStore = SecureKeyStore(context)
}

class MorningOSApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MorningOSNotifications.createChannels(this)
        WorkScheduler.scheduleAll(this)
        // Ensure structural starter defaults exist even if DB was opened before callback fired
        appScope.launch {
            MorningOSDatabase.seedStarterDefaults(container.database)
        }
    }
}
