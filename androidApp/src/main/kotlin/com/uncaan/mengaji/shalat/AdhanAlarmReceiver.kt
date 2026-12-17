package com.uncaan.mengaji.shalat

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.uncaan.mengaji.MainActivity
import com.uncaan.mengaji.R
import com.uncaan.mengaji.feature.shalat.data.notification.PlatformAdhanScheduler
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType

/**
 * BroadcastReceiver invoked by Android `AlarmManager` when a scheduled Adhan or pre-prayer
 * preparation reminder fires.
 *
 * Displays a high-priority Material notification that launches [MainActivity] when tapped.
 */
class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PlatformAdhanScheduler.ACTION_ADHAN_ALARM) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        AdhanNotificationChannels.ensureCreated(context)

        val prayerName = intent.getStringExtra(PlatformAdhanScheduler.EXTRA_PRAYER_NAME) ?: "Shalat"
        val prayerArabic = intent.getStringExtra(PlatformAdhanScheduler.EXTRA_PRAYER_ARABIC).orEmpty()
        val prayerTime = intent.getStringExtra(PlatformAdhanScheduler.EXTRA_PRAYER_TIME).orEmpty()
        val alertTypeName = intent.getStringExtra(PlatformAdhanScheduler.EXTRA_ALERT_TYPE)
        val isPreReminder = intent.getBooleanExtra(PlatformAdhanScheduler.EXTRA_IS_PRE_REMINDER, false)
        val preMinutes = intent.getIntExtra(PlatformAdhanScheduler.EXTRA_PRE_MINUTES, 10)

        val channelId = if (!isPreReminder && alertTypeName == AlertType.FULL_ADHAN.name) {
            AdhanNotificationChannels.CHANNEL_FULL_ADHAN
        } else {
            AdhanNotificationChannels.CHANNEL_GENTLE_CHIME
        }

        val title = if (isPreReminder) {
            "$prayerName in $preMinutes min"
        } else {
            "$prayerName ($prayerArabic) • $prayerTime"
        }
        val body = if (isPreReminder) {
            "Prepare for $prayerName prayer at $prayerTime."
        } else {
            "It is time for $prayerName prayer. Hayya 'alas-salah."
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            prayerName.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(
                if (isPreReminder) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val notificationId = (prayerName.hashCode() and 0x7FFF) + if (isPreReminder) 100 else 0
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
