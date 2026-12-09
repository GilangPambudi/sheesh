package dev.pambudi.sheesh.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshPrefs
import java.time.Instant
import java.time.ZoneId

class PrayerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PrayerNotificationScheduler.ACTION_PRAYER_NOTIFICATION -> {
                handleAlarmTrigger(context, intent)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            ACTION_EXACT_ALARM_PERMISSION_CHANGED,
            -> {
                PrayerNotificationScheduler.reschedule(context)
            }
        }
    }

    private fun handleAlarmTrigger(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val prefs = SheeshPrefs(appContext)
        val settings = prefs.readSettings()
        val cache = prefs.readMonthCache()
        val nowMillis = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val targetTriggerMillis = intent.getLongExtra(
            PrayerNotificationScheduler.EXTRA_TRIGGER_MILLIS,
            -1L,
        )

        if (settings.notificationsEnabled && targetTriggerMillis > 0L) {
            val lateMillis = nowMillis - targetTriggerMillis
            if (lateMillis <= MAX_DELIVERY_LATE_MILLIS) {
                val events = PrayerScheduleCalculator.findNotificationEventsAt(
                    cache = cache,
                    settings = settings,
                    triggerEpochMillis = targetTriggerMillis,
                    zone = zone,
                )
                val delivered = prefs.readDeliveredNotificationKeys()
                for (event in events) {
                    if (event.dedupKey !in delivered) {
                        PrayerNotificationHelper.showPrayerNotification(
                            context = appContext,
                            event = event,
                            cityName = settings.cityName,
                        )
                        prefs.markNotificationDelivered(event.dedupKey)
                    }
                }
            }
        }

        val nextRefMillis = if (targetTriggerMillis > 0L) {
            maxOf(nowMillis, targetTriggerMillis) + 1_000L
        } else {
            nowMillis + 1_000L
        }
        PrayerNotificationScheduler.reschedule(
            context = appContext,
            now = Instant.ofEpochMilli(nextRefMillis).atZone(zone),
        )
    }

    companion object {
        private const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        private const val MAX_DELIVERY_LATE_MILLIS = 20L * 60_000L
    }
}
