package com.uncaan.mengaji.feature.shalat.data.notification

import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import platform.Foundation.NSDate
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/**
 * iOS implementation of [PlatformAdhanScheduler] powered by [UNUserNotificationCenter].
 *
 * Schedules a rolling window of upcoming prayers capped at 60 pending local notifications
 * to stay strictly under Apple's 64-notification queue limit, attaching bundled `<= 30s`
 * `.caf` sound files when present.
 */
actual class PlatformAdhanScheduler : AdhanScheduler {

    private val center: UNUserNotificationCenter =
        UNUserNotificationCenter.currentNotificationCenter()

    actual override suspend fun scheduleUpcomingPrayers(
        schedules: List<DailyPrayerSchedule>,
        settings: ShalatSettings
    ) {
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { _, _ -> }

        cancelAll()

        val nowSeconds = NSDate().timeIntervalSince1970
        var scheduledCount = 0

        for (schedule in schedules) {
            for (entry in schedule.prayers.filter { it.type.isFard }) {
                if (scheduledCount >= MAX_IOS_PENDING_NOTIFICATIONS) return
                val alertConfig = settings.alertFor(entry.type)
                if (alertConfig.alertType == AlertType.SILENT) continue

                val triggerDelta = (entry.timeEpochMillis / 1000.0) - nowSeconds
                if (triggerDelta > 5.0) {
                    val content = UNMutableNotificationContent().apply {
                        setTitle("${entry.type.displayName} • ${entry.formattedTime}")
                        setBody("It is time for ${entry.type.displayName} (${entry.type.arabicName}) prayer.")
                        setSound(
                            when (alertConfig.alertType) {
                                AlertType.FULL_ADHAN -> UNNotificationSound.soundNamed(
                                    settings.selectedMuadzin.iosCafFileName
                                )
                                AlertType.GENTLE_CHIME -> UNNotificationSound.defaultSound()
                                AlertType.SILENT -> null
                            }
                        )
                    }
                    val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                        timeInterval = triggerDelta,
                        repeats = false
                    )
                    val id = "${ID_PREFIX}${schedule.dateIso}_${entry.type.name}_main"
                    center.addNotificationRequest(
                        UNNotificationRequest.requestWithIdentifier(id, content, trigger),
                        withCompletionHandler = null
                    )
                    scheduledCount++
                }

                if (alertConfig.prePrayerMinutes > 0 && scheduledCount < MAX_IOS_PENDING_NOTIFICATIONS) {
                    val preDelta = ((entry.timeEpochMillis - alertConfig.prePrayerMinutes * 60_000L) / 1000.0) - nowSeconds
                    if (preDelta > 5.0) {
                        val content = UNMutableNotificationContent().apply {
                            setTitle("${entry.type.displayName} in ${alertConfig.prePrayerMinutes} min")
                            setBody("Prepare for ${entry.type.displayName} at ${entry.formattedTime}.")
                            setSound(UNNotificationSound.defaultSound())
                        }
                        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                            timeInterval = preDelta,
                            repeats = false
                        )
                        val id = "${ID_PREFIX}${schedule.dateIso}_${entry.type.name}_pre"
                        center.addNotificationRequest(
                            UNNotificationRequest.requestWithIdentifier(id, content, trigger),
                            withCompletionHandler = null
                        )
                        scheduledCount++
                    }
                }
            }
        }
    }

    actual override suspend fun cancelAll() {
        center.removeAllPendingNotificationRequests()
    }

    actual override fun canScheduleExactAlarms(): Boolean = true

    actual override fun hasNotificationPermission(): Boolean = true

    actual override fun openNotificationSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url)
    }

    private companion object {
        private const val ID_PREFIX = "mengaji_adhan_"
        private const val MAX_IOS_PENDING_NOTIFICATIONS = 60
    }
}
