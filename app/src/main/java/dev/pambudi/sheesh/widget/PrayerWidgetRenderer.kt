package dev.pambudi.sheesh.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import dev.pambudi.sheesh.MainActivity
import dev.pambudi.sheesh.R
import dev.pambudi.sheesh.data.DaySchedule
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.NextPrayerInfo
import dev.pambudi.sheesh.data.PrayerKey
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshSettings
import dev.pambudi.sheesh.data.WidgetStyle
import dev.pambudi.sheesh.data.WidgetTheme
import java.time.LocalDate

object PrayerWidgetRenderer {

    private data class WidgetPalette(
        val headerBg: Int,
        val bodyBg: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val activeSlotBgRes: Int,
        val idle2x2SlotBgRes: Int,
        val masaPillBgRes: Int,
        val masaPillTextColor: Int,
        val masaRingIconRes: Int,
        val countdownChipBgRes: Int,
    )

    private data class SlotViewIds(
        val key: PrayerKey,
        val slotId: Int,
        val iconId: Int?,
        val timeId: Int,
        val labelId: Int,
    )

    private val fullSlots = listOf(
        SlotViewIds(PrayerKey.SUBUH, R.id.slot_subuh, R.id.icon_subuh, R.id.time_subuh, R.id.label_subuh),
        SlotViewIds(PrayerKey.TERBIT, R.id.slot_terbit, R.id.icon_terbit, R.id.time_terbit, R.id.label_terbit),
        SlotViewIds(PrayerKey.DZUHUR, R.id.slot_dzuhur, R.id.icon_dzuhur, R.id.time_dzuhur, R.id.label_dzuhur),
        SlotViewIds(PrayerKey.ASHAR, R.id.slot_ashar, R.id.icon_ashar, R.id.time_ashar, R.id.label_ashar),
        SlotViewIds(PrayerKey.MAGHRIB, R.id.slot_maghrib, R.id.icon_maghrib, R.id.time_maghrib, R.id.label_maghrib),
        SlotViewIds(PrayerKey.ISYA, R.id.slot_isya, R.id.icon_isya, R.id.time_isya, R.id.label_isya),
    )

    private val textOnlySlots = fullSlots.map { it.copy(iconId = null) }

    fun build(
        context: Context,
        settings: SheeshSettings,
        cache: MonthCache?,
        options: Bundle,
    ): RemoteViews {
        val now = PrayerScheduleCalculator.nowZoned()
        val today = PrayerScheduleCalculator.cityToday(cache, now)
        val schedule = PrayerScheduleCalculator.findDay(cache, today)
        val nextPrayer = PrayerScheduleCalculator.findNextPrayer(cache, now)
        val palette = resolvePalette(context, settings.widgetTheme)
        val alpha255 = (settings.widgetOpacityPercent.coerceIn(45, 100) * 255) / 100
        val launchIntent = buildLaunchIntent(context)

        val view2x1 = build2x1(context, settings, schedule, nextPrayer, palette, alpha255, launchIntent)
        val view3x1 = build3x1(context, settings, today, schedule, nextPrayer, palette, alpha255, launchIntent)
        val view4x1 = build4x1(context, settings, today, schedule, nextPrayer, palette, alpha255, launchIntent)
        val view2x2 = build2x2(context, settings, today, schedule, nextPrayer, palette, alpha255, launchIntent)
        val view4x2 = build4x2(context, settings, today, schedule, nextPrayer, palette, alpha255, launchIntent)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(
                mapOf(
                    SizeF(110f, 56f) to view2x1,
                    SizeF(185f, 56f) to view3x1,
                    SizeF(245f, 56f) to view4x1,
                    SizeF(110f, 130f) to view2x2,
                    SizeF(245f, 130f) to view4x2,
                ),
            )
        } else {
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 72)
            when {
                minWidth < 180 && minHeight < 130 -> view2x1
                minWidth < 180 -> view2x2
                minHeight >= 130 -> view4x2
                minWidth < 240 -> view3x1
                else -> view4x1
            }
        }
    }

    private fun build4x1(
        context: Context,
        settings: SheeshSettings,
        today: LocalDate,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        alpha255: Int,
        launchIntent: PendingIntent,
    ): RemoteViews {
        val isIcon = settings.widgetStyle == WidgetStyle.ICON_HIJRI
        val layoutId = if (isIcon) R.layout.widget_prayer_4x1_icon else R.layout.widget_prayer_4x1_minimal
        val views = RemoteViews(context.packageName, layoutId)
        views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
        applyBandColors(views, palette, alpha255)
        views.setTextViewText(R.id.txt_city, settings.cityName)
        views.setTextColor(R.id.txt_city, palette.textPrimary)

        if (isIcon) {
            views.setInt(R.id.img_chevron, "setColorFilter", palette.textPrimary)
            val hijri = schedule?.hijri?.takeIf { it.isNotBlank() }
                ?.let(PrayerScheduleCalculator::formatCompactHijri)
                ?: PrayerScheduleCalculator.formatMasehiDate(today)
            views.setTextViewText(R.id.txt_hijri, hijri)
            views.setTextColor(R.id.txt_hijri, palette.textSecondary)
            bindPrayerRow(
                views = views,
                slots = fullSlots,
                schedule = schedule,
                next = next,
                palette = palette,
                highlightActive = settings.highlightActivePrayer,
                useBoxHighlight = true,
                showIcons = true,
            )
        } else {
            views.setTextViewText(R.id.txt_date, PrayerScheduleCalculator.formatMasehiDate(today))
            views.setTextColor(R.id.txt_date, palette.textSecondary)
            applyMasaPill(views, palette)
            bindPrayerRow(
                views = views,
                slots = textOnlySlots,
                schedule = schedule,
                next = next,
                palette = palette,
                highlightActive = settings.highlightActivePrayer,
                useBoxHighlight = false,
                showIcons = false,
            )
        }
        return views
    }

    private fun build3x1(
        context: Context,
        settings: SheeshSettings,
        today: LocalDate,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        alpha255: Int,
        launchIntent: PendingIntent,
    ): RemoteViews {
        val isIcon = settings.widgetStyle == WidgetStyle.ICON_HIJRI
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_3x1)
        views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
        applyBandColors(views, palette, alpha255)
        views.setTextViewText(R.id.txt_city, settings.cityName)
        views.setTextColor(R.id.txt_city, palette.textPrimary)
        val dateText = if (isIcon && !schedule?.hijri.isNullOrBlank()) {
            PrayerScheduleCalculator.formatCompactHijri(schedule!!.hijri)
        } else {
            PrayerScheduleCalculator.formatMasehiShortDate(today)
        }
        views.setTextViewText(R.id.txt_date, dateText)
        views.setTextColor(R.id.txt_date, palette.textSecondary)
        bindPrayerRow(
            views = views,
            slots = fullSlots,
            schedule = schedule,
            next = next,
            palette = palette,
            highlightActive = settings.highlightActivePrayer,
            useBoxHighlight = isIcon,
            showIcons = isIcon,
        )
        return views
    }

    private fun build2x1(
        context: Context,
        settings: SheeshSettings,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        alpha255: Int,
        launchIntent: PendingIntent,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_2x1)
        views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
        views.setInt(R.id.bg_full, "setColorFilter", palette.bodyBg)
        views.setInt(R.id.bg_full, "setImageAlpha", alpha255)
        views.setTextViewText(R.id.txt_city, settings.cityName)
        views.setTextColor(R.id.txt_city, palette.textSecondary)
        views.setTextColor(R.id.txt_tag, palette.textSecondary)
        views.setTextColor(R.id.txt_next_name, palette.textPrimary)
        views.setTextColor(R.id.txt_next_time, palette.textPrimary)
        views.setTextColor(R.id.chronometer_next, palette.accent)

        if (next != null) {
            views.setTextViewText(R.id.txt_next_name, next.key.label)
            views.setTextViewText(R.id.txt_next_time, next.timeText)
            bindChronometer(views, next.triggerEpochMillis, "-%s")
        } else {
            views.setTextViewText(R.id.txt_next_name, if (schedule == null) "Memuat" else "Shubuh")
            views.setTextViewText(R.id.txt_next_time, "--:--")
            views.setViewVisibility(R.id.chronometer_next, View.GONE)
        }
        return views
    }

    private fun build2x2(
        context: Context,
        settings: SheeshSettings,
        today: LocalDate,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        alpha255: Int,
        launchIntent: PendingIntent,
    ): RemoteViews {
        val isIcon = settings.widgetStyle == WidgetStyle.ICON_HIJRI
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_2x2)
        views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
        applyBandColors(views, palette, alpha255)
        views.setTextViewText(R.id.txt_city, settings.cityName)
        views.setTextColor(R.id.txt_city, palette.textPrimary)
        val dateText = if (isIcon && !schedule?.hijri.isNullOrBlank()) {
            PrayerScheduleCalculator.formatCompactHijri(schedule!!.hijri)
        } else {
            PrayerScheduleCalculator.formatMasehiDate(today)
        }
        views.setTextViewText(R.id.txt_date, dateText)
        views.setTextColor(R.id.txt_date, palette.textSecondary)

        for (slot in textOnlySlots) {
            val time = schedule?.timeFor(slot.key) ?: "--:--"
            val isNext = settings.highlightActivePrayer && next?.key == slot.key
            views.setTextViewText(slot.timeId, time)
            views.setTextViewText(slot.labelId, slot.key.label)
            views.setTextColor(slot.timeId, if (isNext && !isIcon) palette.accent else palette.textPrimary)
            views.setTextColor(slot.labelId, palette.textSecondary)
            views.setInt(
                slot.slotId,
                "setBackgroundResource",
                if (isNext) palette.activeSlotBgRes else palette.idle2x2SlotBgRes,
            )
        }
        return views
    }

    private fun build4x2(
        context: Context,
        settings: SheeshSettings,
        today: LocalDate,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        alpha255: Int,
        launchIntent: PendingIntent,
    ): RemoteViews {
        val isIcon = settings.widgetStyle == WidgetStyle.ICON_HIJRI
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_4x2)
        views.setOnClickPendingIntent(R.id.widget_root, launchIntent)
        applyBandColors(views, palette, alpha255)
        views.setInt(R.id.bg_banner, "setColorFilter", palette.headerBg)
        views.setInt(R.id.bg_banner, "setImageAlpha", alpha255)
        views.setTextViewText(R.id.txt_city, settings.cityName)
        views.setTextColor(R.id.txt_city, palette.textPrimary)
        views.setTextViewText(R.id.txt_date, PrayerScheduleCalculator.formatMasehiFullDate(today))
        views.setTextColor(R.id.txt_date, palette.textSecondary)
        views.setViewVisibility(R.id.img_chevron, if (isIcon) View.VISIBLE else View.GONE)
        views.setInt(R.id.img_chevron, "setColorFilter", palette.textPrimary)
        views.setViewVisibility(R.id.masa_pill, if (isIcon) View.GONE else View.VISIBLE)
        applyMasaPill(views, palette)

        val hijriText = schedule?.hijri?.takeIf { it.isNotBlank() } ?: "KHGT Muhammadiyah"
        views.setTextViewText(R.id.txt_hijri, hijriText)
        views.setTextColor(R.id.txt_hijri, palette.textSecondary)
        views.setInt(R.id.countdown_chip, "setBackgroundResource", palette.countdownChipBgRes)
        views.setTextColor(R.id.txt_next_name, palette.accent)
        views.setTextColor(R.id.chronometer_next, palette.accent)

        if (next != null) {
            views.setViewVisibility(R.id.countdown_chip, View.VISIBLE)
            views.setTextViewText(R.id.txt_next_name, "${next.key.label} · ")
            bindChronometer(views, next.triggerEpochMillis, "%s")
        } else {
            views.setViewVisibility(R.id.countdown_chip, View.GONE)
        }

        bindPrayerRow(
            views = views,
            slots = fullSlots,
            schedule = schedule,
            next = next,
            palette = palette,
            highlightActive = settings.highlightActivePrayer,
            useBoxHighlight = isIcon,
            showIcons = isIcon,
        )

        views.setTextViewText(R.id.txt_imsak, "Imsak ${schedule?.imsak ?: "--:--"}")
        views.setTextViewText(R.id.txt_dhuha, "Dhuha ${schedule?.dhuha ?: "--:--"}")
        views.setTextViewText(
            R.id.txt_elevation,
            if (schedule != null) "Elevasi ${schedule.elevation} m" else "KHGT",
        )
        views.setTextColor(R.id.txt_imsak, palette.textSecondary)
        views.setTextColor(R.id.txt_dhuha, palette.textSecondary)
        views.setTextColor(R.id.txt_elevation, palette.textSecondary)
        return views
    }

    private fun bindPrayerRow(
        views: RemoteViews,
        slots: List<SlotViewIds>,
        schedule: DaySchedule?,
        next: NextPrayerInfo?,
        palette: WidgetPalette,
        highlightActive: Boolean,
        useBoxHighlight: Boolean,
        showIcons: Boolean,
    ) {
        for (slot in slots) {
            val time = schedule?.timeFor(slot.key) ?: "--:--"
            val isNext = highlightActive && next?.key == slot.key
            views.setTextViewText(slot.timeId, time)
            views.setTextViewText(slot.labelId, slot.key.label)
            views.setTextColor(
                slot.timeId,
                if (isNext && !useBoxHighlight) palette.accent else palette.textPrimary,
            )
            views.setTextColor(slot.labelId, palette.textSecondary)
            views.setInt(
                slot.slotId,
                "setBackgroundResource",
                if (isNext && useBoxHighlight) palette.activeSlotBgRes else 0,
            )
            if (slot.iconId != null) {
                views.setViewVisibility(slot.iconId, if (showIcons) View.VISIBLE else View.GONE)
                views.setInt(slot.iconId, "setColorFilter", palette.textPrimary)
            }
        }
    }

    private fun applyBandColors(views: RemoteViews, palette: WidgetPalette, alpha255: Int) {
        views.setInt(R.id.bg_header, "setColorFilter", palette.headerBg)
        views.setInt(R.id.bg_header, "setImageAlpha", alpha255)
        views.setInt(R.id.bg_body, "setColorFilter", palette.bodyBg)
        views.setInt(R.id.bg_body, "setImageAlpha", alpha255)
    }

    private fun applyMasaPill(views: RemoteViews, palette: WidgetPalette) {
        views.setInt(R.id.masa_pill, "setBackgroundResource", palette.masaPillBgRes)
        views.setImageViewResource(R.id.img_masa_ring, palette.masaRingIconRes)
        views.setTextViewText(R.id.txt_masa, "MASA")
        views.setTextColor(R.id.txt_masa, palette.masaPillTextColor)
    }

    private fun bindChronometer(views: RemoteViews, triggerEpochMillis: Long, format: String) {
        val remainingMs = (triggerEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val base = SystemClock.elapsedRealtime() + remainingMs
        views.setViewVisibility(R.id.chronometer_next, View.VISIBLE)
        views.setChronometer(R.id.chronometer_next, base, format, true)
        views.setChronometerCountDown(R.id.chronometer_next, true)
    }

    private fun buildLaunchIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun resolvePalette(context: Context, theme: WidgetTheme): WidgetPalette = when (theme) {
        WidgetTheme.NAVY_KHGT -> WidgetPalette(
            headerBg = Color.parseColor("#233764"),
            bodyBg = Color.parseColor("#172445"),
            textPrimary = Color.WHITE,
            textSecondary = Color.parseColor("#D6E2F8"),
            accent = Color.parseColor("#43DB9A"),
            activeSlotBgRes = R.drawable.bg_widget_slot_active_dark,
            idle2x2SlotBgRes = R.drawable.bg_widget_slot_idle_dark,
            masaPillBgRes = R.drawable.bg_widget_pill_light,
            masaPillTextColor = Color.parseColor("#142244"),
            masaRingIconRes = R.drawable.ic_masa_ring_dark,
            countdownChipBgRes = R.drawable.bg_widget_countdown_chip_dark,
        )

        WidgetTheme.MATERIAL_YOU -> {
            val header = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.getColor(context, android.R.color.system_accent1_800)
            } else {
                Color.parseColor("#364468")
            }
            val body = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.getColor(context, android.R.color.system_accent1_900)
            } else {
                Color.parseColor("#242E4A")
            }
            val accent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.getColor(context, android.R.color.system_accent1_200)
            } else {
                Color.parseColor("#8AB4F8")
            }
            WidgetPalette(
                headerBg = header,
                bodyBg = body,
                textPrimary = Color.parseColor("#EEF2FF"),
                textSecondary = Color.parseColor("#D2DCFC"),
                accent = accent,
                activeSlotBgRes = R.drawable.bg_widget_slot_active_dark,
                idle2x2SlotBgRes = R.drawable.bg_widget_slot_idle_dark,
                masaPillBgRes = R.drawable.bg_widget_pill_material,
                masaPillTextColor = Color.parseColor("#18294D"),
                masaRingIconRes = R.drawable.ic_masa_ring_dark,
                countdownChipBgRes = R.drawable.bg_widget_countdown_chip_dark,
            )
        }

        WidgetTheme.OLED_DARK -> WidgetPalette(
            headerBg = Color.parseColor("#16181E"),
            bodyBg = Color.parseColor("#08090C"),
            textPrimary = Color.WHITE,
            textSecondary = Color.parseColor("#C6CCD8"),
            accent = Color.parseColor("#43DB9A"),
            activeSlotBgRes = R.drawable.bg_widget_slot_active_oled,
            idle2x2SlotBgRes = R.drawable.bg_widget_slot_idle_dark,
            masaPillBgRes = R.drawable.bg_widget_pill_dark,
            masaPillTextColor = Color.WHITE,
            masaRingIconRes = R.drawable.ic_masa_ring,
            countdownChipBgRes = R.drawable.bg_widget_countdown_chip_dark,
        )

        WidgetTheme.LIGHT -> WidgetPalette(
            headerBg = Color.parseColor("#EEF3FC"),
            bodyBg = Color.WHITE,
            textPrimary = Color.parseColor("#132142"),
            textSecondary = Color.parseColor("#516183"),
            accent = Color.parseColor("#0F9D68"),
            activeSlotBgRes = R.drawable.bg_widget_slot_active_light,
            idle2x2SlotBgRes = R.drawable.bg_widget_slot_idle_light,
            masaPillBgRes = R.drawable.bg_widget_pill_navy,
            masaPillTextColor = Color.WHITE,
            masaRingIconRes = R.drawable.ic_masa_ring,
            countdownChipBgRes = R.drawable.bg_widget_countdown_chip_light,
        )
    }
}
