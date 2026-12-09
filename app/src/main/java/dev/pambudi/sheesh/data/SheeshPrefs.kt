package dev.pambudi.sheesh.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class SheeshPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readSettings(): SheeshSettings {
        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: SheeshSettings.DEFAULT_LAT
        val lng = prefs.getString(KEY_LNG, null)?.toDoubleOrNull() ?: SheeshSettings.DEFAULT_LNG
        val city = prefs.getString(KEY_CITY, null)?.takeIf { it.isNotBlank() } ?: SheeshSettings.DEFAULT_CITY
        return SheeshSettings(
            lat = lat,
            lng = lng,
            cityName = city,
            useAutoLocation = prefs.getBoolean(KEY_AUTO_LOCATION, false),
            widgetStyle = enumOrDefault(prefs.getString(KEY_WIDGET_STYLE, null), WidgetStyle.ICON_HIJRI),
            widgetTheme = enumOrDefault(prefs.getString(KEY_WIDGET_THEME, null), WidgetTheme.NAVY_KHGT),
            widgetOpacityPercent = prefs.getInt(KEY_WIDGET_OPACITY, 100).coerceIn(45, 100),
            highlightActivePrayer = prefs.getBoolean(KEY_HIGHLIGHT_ACTIVE, true),
            appPalette = enumOrDefault(prefs.getString(KEY_APP_PALETTE, null), AppPalette.NAVY_KHGT),
            appThemeMode = enumOrDefault(prefs.getString(KEY_APP_THEME_MODE, null), AppThemeMode.SYSTEM),
        )
    }

    fun writeSettings(settings: SheeshSettings) {
        prefs.edit()
            .putString(KEY_LAT, settings.lat.toString())
            .putString(KEY_LNG, settings.lng.toString())
            .putString(KEY_CITY, settings.cityName)
            .putBoolean(KEY_AUTO_LOCATION, settings.useAutoLocation)
            .putString(KEY_WIDGET_STYLE, settings.widgetStyle.name)
            .putString(KEY_WIDGET_THEME, settings.widgetTheme.name)
            .putInt(KEY_WIDGET_OPACITY, settings.widgetOpacityPercent.coerceIn(45, 100))
            .putBoolean(KEY_HIGHLIGHT_ACTIVE, settings.highlightActivePrayer)
            .putString(KEY_APP_PALETTE, settings.appPalette.name)
            .putString(KEY_APP_THEME_MODE, settings.appThemeMode.name)
            .apply()
    }

    fun readMonthCache(): MonthCache? {
        val raw = prefs.getString(KEY_MONTH_CACHE, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.getJSONArray("days")
            val days = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(
                        DaySchedule(
                            date = item.getString("date"),
                            dayName = item.optString("dayName", ""),
                            hijri = item.optString("hijri", ""),
                            imsak = item.optString("imsak", "--:--"),
                            subuh = item.optString("subuh", "--:--"),
                            terbit = item.optString("terbit", "--:--"),
                            dhuha = item.optString("dhuha", "--:--"),
                            dzuhur = item.optString("dzuhur", "--:--"),
                            ashar = item.optString("ashar", "--:--"),
                            maghrib = item.optString("maghrib", "--:--"),
                            isya = item.optString("isya", "--:--"),
                            elevation = item.optInt("elevation", 0),
                            timezone = item.optInt("timezone", 7),
                        ),
                    )
                }
            }
            MonthCache(
                yearMonth = root.getString("yearMonth"),
                title = root.optString("title", ""),
                lat = root.getDouble("lat"),
                lng = root.getDouble("lng"),
                fetchedAtMillis = root.optLong("fetchedAtMillis", 0L),
                days = days,
            )
        }.getOrNull()
    }

    fun writeMonthCache(cache: MonthCache) {
        val daysArr = JSONArray()
        cache.days.forEach { day ->
            daysArr.put(
                JSONObject()
                    .put("date", day.date)
                    .put("dayName", day.dayName)
                    .put("hijri", day.hijri)
                    .put("imsak", day.imsak)
                    .put("subuh", day.subuh)
                    .put("terbit", day.terbit)
                    .put("dhuha", day.dhuha)
                    .put("dzuhur", day.dzuhur)
                    .put("ashar", day.ashar)
                    .put("maghrib", day.maghrib)
                    .put("isya", day.isya)
                    .put("elevation", day.elevation)
                    .put("timezone", day.timezone),
            )
        }
        val root = JSONObject()
            .put("yearMonth", cache.yearMonth)
            .put("title", cache.title)
            .put("lat", cache.lat)
            .put("lng", cache.lng)
            .put("fetchedAtMillis", cache.fetchedAtMillis)
            .put("days", daysArr)
        prefs.edit().putString(KEY_MONTH_CACHE, root.toString()).apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
        raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    companion object {
        private const val PREFS_NAME = "sheesh_prefs"
        private const val KEY_LAT = "lat"
        private const val KEY_LNG = "lng"
        private const val KEY_CITY = "city_name"
        private const val KEY_AUTO_LOCATION = "use_auto_location"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_WIDGET_THEME = "widget_theme"
        private const val KEY_WIDGET_OPACITY = "widget_opacity"
        private const val KEY_HIGHLIGHT_ACTIVE = "highlight_active"
        private const val KEY_APP_PALETTE = "app_palette"
        private const val KEY_APP_THEME_MODE = "app_theme_mode"
        private const val KEY_MONTH_CACHE = "month_cache_json"
    }
}
