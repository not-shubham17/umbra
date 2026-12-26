package io.github.notshubham17.umbra

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import io.github.notshubham17.umbra.services.IslandEventController

class UmbraApplication : Application() {

    lateinit var controller: IslandEventController
        private set

    override fun onCreate() {
        super.onCreate()
        controller = IslandEventController(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        controller.onConfigurationChanged(newConfig)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        val constrained = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        controller.onMemoryPressure(constrained)
    }
}
