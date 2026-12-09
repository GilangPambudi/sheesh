package dev.pambudi.sheesh.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.pambudi.sheesh.MainActivity
import dev.pambudi.sheesh.R
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.PrayerNotificationEvent
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshPrefs
import dev.pambudi.sheesh.data.SheeshSettings

object PrayerNotificationHelper {
    const val CHANNEL_ID = "sheesh_prayer_reminders"
    private const val CHANNEL_NAME = "Pengingat Waktu Sholat"
    private const val CHANNEL_DESCRIPTION = "Notifikasi sebelum, saat, dan sesudah waktu sholat KHGT"
    private const val TEST_NOTIFICATION_ID = 2999
    private const val CONTENT_REQUEST_CODE = 3101

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return manager.canScheduleExactAlarms()
    }

    fun showPrayerNotification(
        context: Context,
        event: PrayerNotificationEvent,
        cityName: String,
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val cache = SheeshPrefs(context).readMonthCache()
        val zoneLabel = if (PrayerScheduleCalculator.cityZoneDiffersFromDevice(cache)) {
            cache?.days?.firstOrNull()?.timezone?.let(PrayerScheduleCalculator::shortTimezoneLabel)
        } else {
            null
        }
        val (title, body) = PrayerScheduleCalculator.formatNotificationCopy(event, cityName, zoneLabel)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sheesh)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(buildOpenAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()
        val notificationId = 2000 + event.prayer.ordinal * 10 + event.phase.ordinal
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun showTestNotification(
        context: Context,
        settings: SheeshSettings,
        cache: MonthCache?,
    ): Boolean {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val next = PrayerScheduleCalculator.findNextNotificationBatch(cache, settings).firstOrNull()
        val body = if (next != null) {
            "Aktif untuk ${settings.cityName} · Berikutnya: ${PrayerScheduleCalculator.formatNotificationSummary(next)}"
        } else {
            "Pengingat sholat aktif untuk ${settings.cityName}."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sheesh)
            .setContentTitle("Tes Pengingat Sheesh")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(buildOpenAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()
        NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        return true
    }

    private fun buildOpenAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
