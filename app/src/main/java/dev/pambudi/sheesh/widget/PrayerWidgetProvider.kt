package dev.pambudi.sheesh.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import dev.pambudi.sheesh.data.PrayerRepository
import dev.pambudi.sheesh.data.SheeshPrefs

class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val repository = PrayerRepository(SheeshPrefs(context))
        val views = PrayerWidgetRenderer.build(
            context = context,
            settings = repository.getSettings(),
            cache = repository.getMonthCache(),
            options = newOptions,
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            PrayerWidgetAlarmScheduler.ACTION_ALARM_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            -> refreshAllWidgets(context)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MonthlySyncWorker.ensurePeriodicScheduled(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        PrayerWidgetAlarmScheduler.cancel(context)
        if (!SheeshPrefs(context).readSettings().notificationsEnabled) {
            MonthlySyncWorker.cancelAll(context)
        }
    }

    companion object {
        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, PrayerWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) {
                PrayerWidgetAlarmScheduler.cancel(appContext)
                return
            }
            updateWidgets(appContext, manager, ids)
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray,
        ) {
            val repository = PrayerRepository(SheeshPrefs(context))
            val settings = repository.getSettings()
            val cache = repository.getMonthCache()
            for (id in widgetIds) {
                val options = manager.getAppWidgetOptions(id)
                val views = PrayerWidgetRenderer.build(context, settings, cache, options)
                manager.updateAppWidget(id, views)
            }
            PrayerWidgetAlarmScheduler.scheduleNext(context, cache)
            MonthlySyncWorker.ensurePeriodicScheduled(context)
            if (repository.needsSync(settings, cache)) {
                MonthlySyncWorker.enqueueOneTimeIfNeeded(context)
            }
        }
    }
}
