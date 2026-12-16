package com.uncaan.mengaji.shalat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * BroadcastReceiver that restores scheduled Adhan alarms after device reboot, timezone travel,
 * manual clock change, or app update.
 */
class AdhanBootReceiver : BroadcastReceiver(), KoinComponent {

    private val shalatRepository: ShalatRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                shalatRepository.rescheduleAllAdhanAlerts()
                AdhanWorkScheduler.schedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
