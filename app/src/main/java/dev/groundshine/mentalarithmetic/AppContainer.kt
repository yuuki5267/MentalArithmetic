package dev.groundshine.mentalarithmetic

import android.app.Activity
import android.app.Application
import android.content.Context
import dev.groundshine.mentalarithmetic.data.BestScoreRepository
import dev.groundshine.mentalarithmetic.data.DataStoreBestScoreRepository
import dev.groundshine.mentalarithmetic.data.DataStoreSettingsRepository
import dev.groundshine.mentalarithmetic.data.DataStores
import dev.groundshine.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency injection: the one place that creates the app's long-lived objects, so each
 * exists once per process. Activities ask the container instead of constructing dependencies.
 */
class AppContainer(context: Context) {

    /**
     * Lives as long as the process (never cancelled). SupervisorJob: one failed child doesn't cancel
     * the others. IO dispatcher: it only runs disk work.
     */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(DataStores.settings(context, applicationScope))

    val bestScoreRepository: BestScoreRepository =
        DataStoreBestScoreRepository(DataStores.scores(context, applicationScope))
}

/** Created by Android once per process, before any Activity; registered in the manifest. */
class MentalArithmeticApp : Application() {

    /** Built on first access (thread-safe), so starting the app does no extra work up front. */
    val container: AppContainer by lazy { AppContainer(this) }
}

/** Shortcut for activities: `appContainer.settingsRepository`. */
val Activity.appContainer: AppContainer
    get() = (application as MentalArithmeticApp).container
