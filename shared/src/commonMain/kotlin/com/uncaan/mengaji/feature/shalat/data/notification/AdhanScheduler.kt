package com.uncaan.mengaji.feature.shalat.data.notification

import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings

/**
 * Cross-platform native scheduler for daily Adhan alarms and pre-prayer preparation reminders.
 *
 * Platform implementations:
 * - **Android:** `AlarmManager` (`setExactAndAllowWhileIdle` with graceful inexact fallback when
 *   `SCHEDULE_EXACT_ALARM` is not granted) + `WorkManager` daily rescheduler.
 * - **iOS:** `UNUserNotificationCenter` rolling 7-day local notification queue (capped <= 64 pending items).
 *
 * @see PlatformAdhanScheduler
 */
interface AdhanScheduler {

    /**
     * Schedules native notifications/alarms for all upcoming obligatory prayers in [schedules]
     * according to [settings].
     *
     * @param schedules Rolling list of upcoming [DailyPrayerSchedule] days (typically 2–7 days).
     * @param settings Active [ShalatSettings] containing alert types, pre-prayer minutes, and Muadzin.
     */
    suspend fun scheduleUpcomingPrayers(
        schedules: List<DailyPrayerSchedule>,
        settings: ShalatSettings
    )

    /** Cancels all pending Adhan and pre-prayer notifications scheduled by MeNgaji. */
    suspend fun cancelAll()

    /**
     * Reports whether exact alarm scheduling is currently permitted by the OS.
     *
     * @return `true` if exact alarms are allowed (always `true` on iOS and Android API < 31).
     */
    fun canScheduleExactAlarms(): Boolean

    /**
     * Reports whether the app holds OS notification posting permission.
     *
     * @return `true` if notifications can be displayed.
     */
    fun hasNotificationPermission(): Boolean

    /** Opens the OS app notification settings screen for user remediation. */
    fun openNotificationSettings()
}

/**
 * Platform-native implementation of [AdhanScheduler].
 *
 * @see AdhanScheduler
 */
expect class PlatformAdhanScheduler : AdhanScheduler {
    override suspend fun scheduleUpcomingPrayers(
        schedules: List<DailyPrayerSchedule>,
        settings: ShalatSettings
    )
    override suspend fun cancelAll()
    override fun canScheduleExactAlarms(): Boolean
    override fun hasNotificationPermission(): Boolean
    override fun openNotificationSettings()
}
