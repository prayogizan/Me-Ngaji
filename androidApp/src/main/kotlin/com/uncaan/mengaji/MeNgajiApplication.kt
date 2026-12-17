package com.uncaan.mengaji

import android.app.Application
import com.uncaan.mengaji.core.di.initKoin
import com.uncaan.mengaji.core.domain.model.AppConfig
import com.uncaan.mengaji.core.domain.model.AppEnvironment
import com.uncaan.mengaji.shalat.AdhanNotificationChannels
import com.uncaan.mengaji.shalat.AdhanWorkScheduler
import com.uncaan.mengaji.widget.worker.DailyAyahWorkScheduler
import org.koin.android.ext.koin.androidContext

/**
 * Android [Application] subclass for the MeNgaji application.
 *
 * Initializes the global Koin dependency injection container during process startup.
 * Initializing Koin here guarantees that background components—such as Glance widget receivers,
 * action callbacks, WorkManager workers, and broadcast handlers—can safely resolve dependencies
 * without requiring [MainActivity] to be launched first.
 *
 * Also enqueues the 24-hour periodic background refresh via [DailyAyahWorkScheduler] to keep
 * the Daily Ayah widget synchronized.
 *
 * @see initKoin
 * @see AppConfig
 * @see DailyAyahWorkScheduler
 */
class MeNgajiApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        val environment = when (BuildConfig.FLAVOR.lowercase()) {
            "dev" -> AppEnvironment.DEV
            else -> AppEnvironment.PROD
        }

        val appConfig = AppConfig(
            environment = environment,
            appVersion = BuildConfig.VERSION_NAME,
            buildNumber = BuildConfig.VERSION_CODE,
            isDebug = BuildConfig.DEBUG
        )

        initKoin(appConfig = appConfig) {
            androidContext(this@MeNgajiApplication)
        }

        // Schedule periodic background refresh for Daily Ayah widget
        DailyAyahWorkScheduler.schedule(this)

        // Ensure Adhan notification channels exist and schedule daily alarm refresh
        AdhanNotificationChannels.ensureCreated(this)
        AdhanWorkScheduler.schedule(this)
    }
}
