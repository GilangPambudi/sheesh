package dev.pambudi.sheesh.data

class PrayerRepository(
    private val prefs: SheeshPrefs,
    private val api: KhgtApiClient = KhgtApiClient(),
) {
    fun getSettings(): SheeshSettings = prefs.readSettings()

    fun saveSettings(settings: SheeshSettings) {
        prefs.writeSettings(settings)
    }

    fun getMonthCache(): MonthCache? = prefs.readMonthCache()

    fun needsSync(settings: SheeshSettings = getSettings(), cache: MonthCache? = getMonthCache()): Boolean {
        if (cache == null) return true
        val currentMonth = PrayerScheduleCalculator.yearMonthIso()
        if (cache.yearMonth != currentMonth) return true
        val moved = LocationResolver.distanceMeters(cache.lat, cache.lng, settings.lat, settings.lng)
        return moved > LOCATION_SYNC_THRESHOLD_METERS
    }

    suspend fun syncCurrentMonth(force: Boolean = false): Result<MonthCache> {
        val settings = getSettings()
        val cached = getMonthCache()
        if (!force && cached != null && !needsSync(settings, cached)) {
            return Result.success(cached)
        }
        val today = PrayerScheduleCalculator.todayIso()
        val result = api.fetchMonthlySchedule(settings.lat, settings.lng, today)
        result.onSuccess { fresh ->
            prefs.writeMonthCache(fresh)
        }
        return result
    }

    suspend fun searchCity(query: String): Result<List<CitySearchResult>> =
        api.searchCity(query)

    companion object {
        private const val LOCATION_SYNC_THRESHOLD_METERS = 15_000f
    }
}
