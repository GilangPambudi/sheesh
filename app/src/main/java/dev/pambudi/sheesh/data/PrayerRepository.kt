package dev.pambudi.sheesh.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    suspend fun syncCurrentMonth(force: Boolean = false): Result<MonthCache> = SYNC_LOCK.withLock {
        val settings = getSettings()
        val cached = getMonthCache()
        if (!force && cached != null && !needsSync(settings, cached)) {
            return@withLock Result.success(cached)
        }
        val today = PrayerScheduleCalculator.todayIso()
        val result = api.fetchMonthlySchedule(settings.lat, settings.lng, today)
        result.mapCatching { fresh ->
            // Lokasi bisa berganti selama request berjalan; jangan timpa jadwal kota baru dengan kota lama.
            val latest = getSettings()
            val moved = LocationResolver.distanceMeters(fresh.lat, fresh.lng, latest.lat, latest.lng)
            if (moved > LOCATION_SYNC_THRESHOLD_METERS) {
                getMonthCache() ?: throw IllegalStateException("Lokasi berubah saat sinkron, coba lagi")
            } else {
                prefs.writeMonthCache(fresh)
                fresh
            }
        }
    }

    /**
     * Ganti lokasi secara atomik: ambil jadwal untuk koordinat baru dulu, lalu simpan lokasi + jadwal
     * bersamaan. Kalau gagal, lokasi dan jadwal lama tetap utuh (tidak ada nama kota baru dengan jam kota lama).
     */
    suspend fun switchLocation(
        lat: Double,
        lng: Double,
        applyLocation: (SheeshSettings) -> SheeshSettings,
    ): Result<Pair<SheeshSettings, MonthCache>> = SYNC_LOCK.withLock {
        val today = PrayerScheduleCalculator.todayIso()
        api.fetchMonthlySchedule(lat, lng, today).map { fresh ->
            val updated = applyLocation(getSettings())
            prefs.writeMonthCache(fresh)
            prefs.writeSettings(updated)
            updated to fresh
        }
    }

    suspend fun searchCity(query: String): Result<List<CitySearchResult>> =
        api.searchCity(query)

    companion object {
        const val LOCATION_SYNC_THRESHOLD_METERS = 15_000f

        /** Satu kunci untuk semua instance (ViewModel, worker) agar sinkron tidak saling menimpa. */
        private val SYNC_LOCK = Mutex()
    }
}
