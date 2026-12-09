package dev.pambudi.sheesh.widget

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.PrayerScheduleCalculator

object PrayerWidgetAlarmScheduler {
    const val ACTION_ALARM_TICK = "dev.pambudi.sheesh.ACTION_ALARM_TICK"
    private const val REQUEST_CODE = 4107
    private const val INEXACT_WINDOW_MS = 60_000L

    /**
     * Alarm widget memakai RTC (bukan RTC_WAKEUP): HP yang sedang tidur tidak dibangunkan hanya untuk
     * memindah sorotan. Alarm yang lewat saat layar mati langsung dijalankan begitu HP bangun,
     * jadi widget sudah benar saat dilihat. Kalau izin alarm presisi ada, waktunya tepat;
     * kalau tidak, dipakai jendela 1 menit (tetap tanpa membangunkan HP).
     */
    @SuppressLint("ScheduleExactAlarm")
    fun scheduleNext(context: Context, cache: MonthCache?) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = PrayerScheduleCalculator.nextAlarmTriggerMillis(cache)
        val pendingIntent = buildPendingIntent(context)
        manager.cancel(pendingIntent)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (canExact) {
            manager.setExact(AlarmManager.RTC, triggerAtMillis, pendingIntent)
        } else {
            manager.setWindow(AlarmManager.RTC, triggerAtMillis, INEXACT_WINDOW_MS, pendingIntent)
        }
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
