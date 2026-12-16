package com.uncaan.mengaji.shalat

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/**
 * Registers Android O+ notification channels for MeNgaji Adhan alerts and pre-prayer chimes.
 *
 * Separate channels are registered for Full Adhan (`IMPORTANCE_HIGH` with alarm/notification
 * audio attributes) and Gentle Chime (`IMPORTANCE_DEFAULT`) so users can also customize system
 * channel behavior independently.
 */
object AdhanNotificationChannels {

    /** Channel ID for obligatory prayer Adhan notifications. */
    const val CHANNEL_FULL_ADHAN: String = "mengaji_adhan_full_v1"

    /** Channel ID for gentle chime and pre-prayer preparation reminders. */
    const val CHANNEL_GENTLE_CHIME: String = "mengaji_adhan_chime_v1"

    /**
     * Ensures all Shalat notification channels exist on API 26+. Safe to call repeatedly on app start.
     *
     * @param context Android application context.
     */
    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val adhanChannel = NotificationChannel(
            CHANNEL_FULL_ADHAN,
            "Adhan Prayer Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Timely Adhan alerts for the five daily obligatory prayers."
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), audioAttrs)
            enableVibration(true)
        }

        val chimeChannel = NotificationChannel(
            CHANNEL_GENTLE_CHIME,
            "Pre-Prayer & Gentle Chimes",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders before prayer times begin."
            enableVibration(true)
        }

        manager.createNotificationChannel(adhanChannel)
        manager.createNotificationChannel(chimeChannel)
    }
}
