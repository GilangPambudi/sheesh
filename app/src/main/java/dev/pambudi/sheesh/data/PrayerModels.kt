package dev.pambudi.sheesh.data

enum class PrayerKey(val label: String) {
    SUBUH("Shubuh"),
    TERBIT("Terbit"),
    DZUHUR("Dhuhur"),
    ASHAR("Ashar"),
    MAGHRIB("Magrib"),
    ISYA("Isya"),
}

enum class PrayerReminderPhase {
    BEFORE,
    AT_TIME,
    AFTER,
}

enum class WidgetStyle {
    ICON_HIJRI,
    MINIMAL_MASEHI,
}

enum class WidgetTheme {
    NAVY_KHGT,
    MATERIAL_YOU,
    OLED_DARK,
    LIGHT,
}

enum class AppPalette {
    NAVY_KHGT,
    WALLPAPER,
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class DaySchedule(
    val date: String,
    val dayName: String,
    val hijri: String,
    val imsak: String,
    val subuh: String,
    val terbit: String,
    val dhuha: String,
    val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String,
    val elevation: Int,
    val timezone: Int,
) {
    fun timeFor(key: PrayerKey): String = when (key) {
        PrayerKey.SUBUH -> subuh
        PrayerKey.TERBIT -> terbit
        PrayerKey.DZUHUR -> dzuhur
        PrayerKey.ASHAR -> ashar
        PrayerKey.MAGHRIB -> maghrib
        PrayerKey.ISYA -> isya
    }
}

data class MonthCache(
    val yearMonth: String,
    val title: String,
    val lat: Double,
    val lng: Double,
    val fetchedAtMillis: Long,
    val days: List<DaySchedule>,
)

data class CitySearchResult(
    val name: String,
    val shortName: String,
    val lat: Double,
    val lng: Double,
)

data class NextPrayerInfo(
    val key: PrayerKey,
    val timeText: String,
    val triggerEpochMillis: Long,
    val isTomorrow: Boolean,
)

data class PrayerNotificationEvent(
    val prayer: PrayerKey,
    val phase: PrayerReminderPhase,
    val prayerTimeText: String,
    val offsetMinutes: Int,
    val triggerEpochMillis: Long,
    val scheduleDate: String,
) {
    val dedupKey: String
        get() = "$scheduleDate|${prayer.name}|${phase.name}|$offsetMinutes"
}

data class SheeshSettings(
    val lat: Double = DEFAULT_LAT,
    val lng: Double = DEFAULT_LNG,
    val cityName: String = DEFAULT_CITY,
    val useAutoLocation: Boolean = false,
    val widgetStyle: WidgetStyle = WidgetStyle.ICON_HIJRI,
    val widgetTheme: WidgetTheme = WidgetTheme.NAVY_KHGT,
    val widgetOpacityPercent: Int = 100,
    val highlightActivePrayer: Boolean = true,
    val appPalette: AppPalette = AppPalette.NAVY_KHGT,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = false,
    val notifyBeforeEnabled: Boolean = true,
    val notifyBeforeMinutes: Int = DEFAULT_BEFORE_MINUTES,
    val notifyAtPrayerEnabled: Boolean = true,
    val notifyAfterEnabled: Boolean = false,
    val notifyAfterMinutes: Int = DEFAULT_AFTER_MINUTES,
    val enabledNotificationPrayers: Set<PrayerKey> = DEFAULT_NOTIFICATION_PRAYERS,
) {
    companion object {
        const val DEFAULT_LAT = -7.9771
        const val DEFAULT_LNG = 112.6340
        const val DEFAULT_CITY = "Kota Malang"
        const val MIN_REMINDER_MINUTES = 1
        const val MAX_REMINDER_MINUTES = 240
        const val DEFAULT_BEFORE_MINUTES = 10
        const val DEFAULT_AFTER_MINUTES = 15
        val DEFAULT_NOTIFICATION_PRAYERS: Set<PrayerKey> = setOf(
            PrayerKey.SUBUH,
            PrayerKey.DZUHUR,
            PrayerKey.ASHAR,
            PrayerKey.MAGHRIB,
            PrayerKey.ISYA,
        )
    }
}
