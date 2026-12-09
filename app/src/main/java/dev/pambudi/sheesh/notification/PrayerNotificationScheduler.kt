package dev.pambudi.sheesh.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.pambudi.sheesh.data.PrayerNotificationEvent
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshPrefs
import dev.pambudi.sheesh.widget.MonthlySyncWorker
import java.time.ZonedDateTime

object PrayerNotificationScheduler {
    const val ACTION_PRAYER_NOTIFICATION = "dev.pambudi.sheesh.ACTION_PRAYER_NOTIFICATION"
    const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"
    private const val REQUEST_CODE = 4209

    fun reschedule(
        context: Context,
        now: ZonedDateTime = PrayerScheduleCalculator.nowZoned(),
    ): PrayerNotificationEvent? {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val prefs = SheeshPrefs(appContext)
        val settings = prefs.readSettings()
        val cache = prefs.readMonthCache()

        manager.cancel(buildPendingIntent(appContext, 0L))

        if (!settings.notificationsEnabled) {
            return null
        }

        PrayerNotificationHelper.ensureChannel(appContext)
        MonthlySyncWorker.ensurePeriodicScheduled(appContext)

        val batch = PrayerScheduleCalculator.findNextNotificationBatch(cache, settings, now)
        val next = batch.firstOrNull() ?: return null
        val pendingIntent = buildPendingIntent(appContext, next.triggerEpochMillis)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (manager.canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    next.triggerEpochMillis,
                    pendingIntent,
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    next.triggerEpochMillis,
                    pendingIntent,
                )
            }
        } else {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                next.triggerEpochMillis,
                pendingIntent,
            )
        }
        return next
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        manager.cancel(buildPendingIntent(appContext, 0L))
    }

    private fun buildPendingIntent(context: Context, triggerEpochMillis: Long): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_PRAYER_NOTIFICATION
            putExtra(EXTRA_TRIGGER_MILLIS, triggerEpochMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
