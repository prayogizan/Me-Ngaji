package com.uncaan.mengaji.feature.shalat.data.notification

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings

/**
 * Android implementation of [PlatformAdhanScheduler] powered by [AlarmManager].
 *
 * Uses `setExactAndAllowWhileIdle` when exact alarms are permitted and gracefully degrades to
 * `setAndAllowWhileIdle` on Android 12+ when `SCHEDULE_EXACT_ALARM` is revoked, preventing
 * `SecurityException` crashes. Broadcasts targeted intents with [ACTION_ADHAN_ALARM] handled by
 * `AdhanAlarmReceiver` in `androidApp`.
 *
 * @param context Android application context.
 */
actual class PlatformAdhanScheduler(
    context: Context
) : AdhanScheduler {

    private val appContext: Context = context.applicationContext
    private val alarmManager: AlarmManager? =
        appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    actual override suspend fun scheduleUpcomingPrayers(
        schedules: List<DailyPrayerSchedule>,
        settings: ShalatSettings
    ) {
        val manager = alarmManager ?: return
        cancelAll()

        val nowMillis = System.currentTimeMillis()
        val exactAllowed = canScheduleExactAlarms()

        schedules.take(MAX_ANDROID_ALARM_DAYS).forEachIndexed { dayIndex, schedule ->
            schedule.prayers
                .filter { it.type.isFard }
                .forEach { entry ->
                    val alertConfig = settings.alertFor(entry.type)
                    if (alertConfig.alertType == AlertType.SILENT) return@forEach

                    // Schedule main prayer alert
                    if (entry.timeEpochMillis > nowMillis) {
                        val mainRequestCode = buildRequestCode(dayIndex, entry.type, isPreReminder = false)
                        val mainIntent = buildPendingIntent(
                            requestCode = mainRequestCode,
                            prayerType = entry.type,
                            formattedTime = entry.formattedTime,
                            alertType = alertConfig.alertType,
                            muadzinId = settings.selectedMuadzin.id,
                            isPreReminder = false,
                            preMinutes = 0
                        )
                        scheduleAlarmSafely(manager, entry.timeEpochMillis, mainIntent, exactAllowed)
                    }

                    // Schedule optional pre-prayer preparation chime
                    if (alertConfig.prePrayerMinutes > 0) {
                        val reminderMillis = entry.timeEpochMillis - alertConfig.prePrayerMinutes * 60_000L
                        if (reminderMillis > nowMillis) {
                            val preRequestCode = buildRequestCode(dayIndex, entry.type, isPreReminder = true)
                            val preIntent = buildPendingIntent(
                                requestCode = preRequestCode,
                                prayerType = entry.type,
                                formattedTime = entry.formattedTime,
                                alertType = AlertType.GENTLE_CHIME,
                                muadzinId = settings.selectedMuadzin.id,
                                isPreReminder = true,
                                preMinutes = alertConfig.prePrayerMinutes
                            )
                            scheduleAlarmSafely(manager, reminderMillis, preIntent, exactAllowed)
                        }
                    }
                }
        }
    }

    actual override suspend fun cancelAll() {
        val manager = alarmManager ?: return
        for (dayIndex in 0 until MAX_ANDROID_ALARM_DAYS) {
            PrayerType.fardPrayers.forEach { type ->
                listOf(false, true).forEach { isPre ->
                    val code = buildRequestCode(dayIndex, type, isPre)
                    val intent = Intent(ACTION_ADHAN_ALARM).setPackage(appContext.packageName)
                    val existing = PendingIntent.getBroadcast(
                        appContext,
                        code,
                        intent,
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (existing != null) {
                        manager.cancel(existing)
                        existing.cancel()
                    }
                }
            }
        }
    }

    actual override fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return alarmManager?.canScheduleExactAlarms() ?: false
    }

    actual override fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    actual override fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    private fun scheduleAlarmSafely(
        manager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        exactAllowed: Boolean
    ) {
        try {
            if (exactAllowed) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildPendingIntent(
        requestCode: Int,
        prayerType: PrayerType,
        formattedTime: String,
        alertType: AlertType,
        muadzinId: String,
        isPreReminder: Boolean,
        preMinutes: Int
    ): PendingIntent {
        val intent = Intent(ACTION_ADHAN_ALARM).apply {
            setPackage(appContext.packageName)
            putExtra(EXTRA_PRAYER_NAME, prayerType.displayName)
            putExtra(EXTRA_PRAYER_ARABIC, prayerType.arabicName)
            putExtra(EXTRA_PRAYER_TIME, formattedTime)
            putExtra(EXTRA_ALERT_TYPE, alertType.name)
            putExtra(EXTRA_MUADZIN_ID, muadzinId)
            putExtra(EXTRA_IS_PRE_REMINDER, isPreReminder)
            putExtra(EXTRA_PRE_MINUTES, preMinutes)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildRequestCode(dayIndex: Int, prayerType: PrayerType, isPreReminder: Boolean): Int {
        val base = 8000 + dayIndex * 20 + prayerType.ordinal * 2
        return if (isPreReminder) base + 1 else base
    }

    companion object {
        /** Broadcast action dispatched when a scheduled Adhan or pre-prayer alarm fires. */
        const val ACTION_ADHAN_ALARM: String = "com.uncaan.mengaji.ACTION_ADHAN_ALARM"

        /** Intent extra carrying the English prayer name. */
        const val EXTRA_PRAYER_NAME: String = "extra_prayer_name"

        /** Intent extra carrying the Arabic prayer name. */
        const val EXTRA_PRAYER_ARABIC: String = "extra_prayer_arabic"

        /** Intent extra carrying the formatted prayer time. */
        const val EXTRA_PRAYER_TIME: String = "extra_prayer_time"

        /** Intent extra carrying the [AlertType] enum name. */
        const val EXTRA_ALERT_TYPE: String = "extra_alert_type"

        /** Intent extra carrying the selected [com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter.id]. */
        const val EXTRA_MUADZIN_ID: String = "extra_muadzin_id"

        /** Intent extra distinguishing pre-prayer preparation reminders from full Adhan alerts. */
        const val EXTRA_IS_PRE_REMINDER: String = "extra_is_pre_reminder"

        /** Intent extra carrying the pre-prayer lead minutes. */
        const val EXTRA_PRE_MINUTES: String = "extra_pre_minutes"

        private const val MAX_ANDROID_ALARM_DAYS = 2
    }
}
