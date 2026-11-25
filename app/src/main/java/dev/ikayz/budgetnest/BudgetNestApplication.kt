package dev.ikayz.budgetnest

import android.app.Application
import dev.ikayz.budgetnest.di.AppContainer

/**
 * Custom [Application] entry point that holds the app-wide [AppContainer]
 * for the lifetime of the process.
 */
class BudgetNestApplication : Application() {

    lateinit var container: AppContainer
        private set

    /**
     * Initializes the shared [AppContainer] once when the application process starts.
     */
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
