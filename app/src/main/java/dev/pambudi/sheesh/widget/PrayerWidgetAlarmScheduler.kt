package dev.pambudi.sheesh.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.PrayerScheduleCalculator

object PrayerWidgetAlarmScheduler {
    const val ACTION_ALARM_TICK = "dev.pambudi.sheesh.ACTION_ALARM_TICK"
    private const val REQUEST_CODE = 4107

    fun scheduleNext(context: Context, cache: MonthCache?) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = PrayerScheduleCalculator.nextAlarmTriggerMillis(cache)
        val pendingIntent = buildPendingIntent(context)
        manager.cancel(pendingIntent)
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        manager.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
            action = ACTION_ALARM_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
