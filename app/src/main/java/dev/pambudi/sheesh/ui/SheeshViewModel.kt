package dev.pambudi.sheesh.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pambudi.sheesh.data.AppPalette
import dev.pambudi.sheesh.data.AppThemeMode
import dev.pambudi.sheesh.data.CitySearchResult
import dev.pambudi.sheesh.data.LocationResolver
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.PrayerKey
import dev.pambudi.sheesh.data.PrayerNotificationEvent
import dev.pambudi.sheesh.data.PrayerRepository
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshPrefs
import dev.pambudi.sheesh.data.SheeshSettings
import dev.pambudi.sheesh.data.WidgetStyle
import dev.pambudi.sheesh.data.WidgetTheme
import dev.pambudi.sheesh.notification.PrayerNotificationHelper
import dev.pambudi.sheesh.notification.PrayerNotificationScheduler
import dev.pambudi.sheesh.widget.PrayerWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SheeshUiState(
    val settings: SheeshSettings = SheeshSettings(),
    val cache: MonthCache? = null,
    val isSyncing: Boolean = false,
    val isResolvingLocation: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val searchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCity: Boolean = false,
    val searchError: String? = null,
    val statusMessage: String? = null,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val nextNotificationEvent: PrayerNotificationEvent? = null,
)

class SheeshViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SheeshPrefs(application)
    private val repository = PrayerRepository(prefs)
    private val locationResolver = LocationResolver(application)

    private val _uiState = MutableStateFlow(
        run {
            val initialSettings = repository.getSettings()
            val initialCache = repository.getMonthCache()
            SheeshUiState(
                settings = initialSettings,
                cache = initialCache,
                hasNotificationPermission = PrayerNotificationHelper.hasPostNotificationPermission(application),
                canScheduleExactAlarms = PrayerNotificationHelper.canScheduleExactAlarms(application),
                nextNotificationEvent = PrayerScheduleCalculator
                    .findNextNotificationBatch(initialCache, initialSettings)
                    .firstOrNull(),
            )
        },
    )
    val uiState: StateFlow<SheeshUiState> = _uiState.asStateFlow()

    init {
        PrayerNotificationHelper.ensureChannel(application)
        if (_uiState.value.settings.notificationsEnabled) {
            rescheduleNotificationsAndRefreshUi()
        }
        viewModelScope.launch {
            if (_uiState.value.settings.useAutoLocation && locationResolver.hasCoarsePermission()) {
                refreshLocationInternal(forceFresh = false, silent = true)
            }
            if (repository.needsSync()) {
                syncSchedule(force = false)
            }
        }
    }

    fun onAppForeground() {
        refreshNotificationCapabilities()
        if (repository.needsSync()) {
            syncSchedule(force = false)
        }
    }

    fun syncSchedule(force: Boolean) {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null) }
            val result = repository.syncCurrentMonth(force = force)
            result.onSuccess { fresh ->
                PrayerWidgetProvider.refreshAllWidgets(getApplication())
                val nextEvent = PrayerNotificationScheduler.reschedule(getApplication())
                _uiState.update {
                    it.copy(
                        cache = fresh,
                        isSyncing = false,
                        errorMessage = null,
                        nextNotificationEvent = nextEvent,
                        statusMessage = if (force) "Jadwal bulan ${fresh.title} diperbarui" else null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = err.message ?: "Gagal mengambil jadwal dari API KHGT",
                    )
                }
            }
        }
    }

    fun updateWidgetStyle(style: WidgetStyle) {
        mutateSettings(refreshWidgets = true) { it.copy(widgetStyle = style) }
    }

    fun updateWidgetTheme(theme: WidgetTheme) {
        mutateSettings(refreshWidgets = true) { it.copy(widgetTheme = theme) }
    }

    fun updateWidgetOpacity(percent: Int) {
        mutateSettings(refreshWidgets = true) { it.copy(widgetOpacityPercent = percent.coerceIn(45, 100)) }
    }

    fun updateHighlightActive(enabled: Boolean) {
        mutateSettings(refreshWidgets = true) { it.copy(highlightActivePrayer = enabled) }
    }

    fun updateAppPalette(palette: AppPalette) {
        mutateSettings(refreshWidgets = false) { it.copy(appPalette = palette) }
    }

    fun updateAppThemeMode(mode: AppThemeMode) {
        mutateSettings(refreshWidgets = false) { it.copy(appThemeMode = mode) }
    }

    fun toggleDarkQuick(currentlyDark: Boolean) {
        val next = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        updateAppThemeMode(next)
    }

    fun hasNotificationPermission(): Boolean =
        PrayerNotificationHelper.hasPostNotificationPermission(getApplication())

    fun refreshNotificationCapabilities() {
        val app = getApplication<Application>()
        val hasPermission = PrayerNotificationHelper.hasPostNotificationPermission(app)
        val canExact = PrayerNotificationHelper.canScheduleExactAlarms(app)
        val nextEvent = if (_uiState.value.settings.notificationsEnabled) {
            PrayerNotificationScheduler.reschedule(app)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                hasNotificationPermission = hasPermission,
                canScheduleExactAlarms = canExact,
                nextNotificationEvent = nextEvent,
            )
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notificationsEnabled = enabled)
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasNotificationPermission = granted) }
        if (granted) {
            setNotificationsEnabled(true)
            _uiState.update { it.copy(statusMessage = "Pengingat waktu sholat aktif") }
        } else {
            setNotificationsEnabled(false)
            _uiState.update {
                it.copy(statusMessage = "Izin notifikasi ditolak; aktifkan lewat Setelan aplikasi")
            }
        }
    }

    fun setNotifyBeforeEnabled(enabled: Boolean) {
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notifyBeforeEnabled = enabled)
        }
    }

    fun setNotifyBeforeMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(
            SheeshSettings.MIN_REMINDER_MINUTES,
            SheeshSettings.MAX_REMINDER_MINUTES,
        )
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notifyBeforeMinutes = clamped)
        }
    }

    fun setNotifyAtPrayerEnabled(enabled: Boolean) {
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notifyAtPrayerEnabled = enabled)
        }
    }

    fun setNotifyAfterEnabled(enabled: Boolean) {
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notifyAfterEnabled = enabled)
        }
    }

    fun setNotifyAfterMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(
            SheeshSettings.MIN_REMINDER_MINUTES,
            SheeshSettings.MAX_REMINDER_MINUTES,
        )
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) {
            it.copy(notifyAfterMinutes = clamped)
        }
    }

    fun toggleNotificationPrayer(prayer: PrayerKey) {
        mutateSettings(refreshWidgets = false, rescheduleNotifications = true) { current ->
            val updated = if (prayer in current.enabledNotificationPrayers) {
                current.enabledNotificationPrayers - prayer
            } else {
                current.enabledNotificationPrayers + prayer
            }
            current.copy(enabledNotificationPrayers = updated)
        }
    }

    fun sendTestNotification() {
        val state = _uiState.value
        val sent = PrayerNotificationHelper.showTestNotification(
            context = getApplication(),
            settings = state.settings,
            cache = state.cache,
        )
        _uiState.update {
            it.copy(
                statusMessage = if (sent) {
                    "Notifikasi tes dikirim"
                } else {
                    "Izin notifikasi belum aktif"
                },
            )
        }
    }

    fun setAutoLocationEnabled(enabled: Boolean) {
        if (!enabled) {
            mutateSettings(refreshWidgets = false) { it.copy(useAutoLocation = false) }
            return
        }
        mutateSettings(refreshWidgets = false) { it.copy(useAutoLocation = true) }
        viewModelScope.launch {
            refreshLocationInternal(forceFresh = true, silent = false)
        }
    }

    fun refreshLocationManually() {
        viewModelScope.launch {
            refreshLocationInternal(forceFresh = true, silent = false)
        }
    }

    fun hasCoarseLocationPermission(): Boolean = locationResolver.hasCoarsePermission()

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            setAutoLocationEnabled(true)
        } else {
            mutateSettings(refreshWidgets = false) { it.copy(useAutoLocation = false) }
            _uiState.update { it.copy(statusMessage = "Izin lokasi ditolak, pakai cari kota manual") }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
    }

    fun submitCitySearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.length < 2) {
            _uiState.update { it.copy(searchError = "Ketik minimal 2 huruf nama kota") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingCity = true, searchError = null) }
            repository.searchCity(query)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            searchResults = results,
                            isSearchingCity = false,
                            searchError = if (results.isEmpty()) "Lokasi tidak ditemukan" else null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingCity = false,
                            searchError = err.message ?: "Gagal mencari kota",
                        )
                    }
                }
        }
    }

    fun selectManualCity(city: CitySearchResult) {
        mutateSettings(refreshWidgets = true, rescheduleNotifications = true) {
            it.copy(
                lat = city.lat,
                lng = city.lng,
                cityName = city.shortName,
                useAutoLocation = false,
            )
        }
        _uiState.update { it.copy(statusMessage = "Lokasi diubah ke ${city.shortName}") }
        syncSchedule(force = true)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private suspend fun refreshLocationInternal(forceFresh: Boolean, silent: Boolean) {
        if (!locationResolver.hasCoarsePermission()) return
        _uiState.update { it.copy(isResolvingLocation = true) }
        val resolved = locationResolver.resolveCoarseLocation(forceFresh = forceFresh)
        _uiState.update { it.copy(isResolvingLocation = false) }
        if (resolved == null) {
            if (!silent) {
                _uiState.update { it.copy(statusMessage = "Lokasi belum tersedia, pastikan layanan lokasi aktif") }
            }
            return
        }
        val current = _uiState.value.settings
        val movedMeters = LocationResolver.distanceMeters(current.lat, current.lng, resolved.lat, resolved.lng)
        mutateSettings(refreshWidgets = true, rescheduleNotifications = true) {
            it.copy(
                lat = resolved.lat,
                lng = resolved.lng,
                cityName = resolved.cityName,
                useAutoLocation = true,
            )
        }
        if (movedMeters > 15_000f || repository.needsSync()) {
            syncSchedule(force = true)
        } else if (!silent) {
            _uiState.update { it.copy(statusMessage = "Lokasi diperbarui: ${resolved.cityName}") }
        }
    }

    private fun rescheduleNotificationsAndRefreshUi() {
        val app = getApplication<Application>()
        val nextEvent = PrayerNotificationScheduler.reschedule(app)
        _uiState.update {
            it.copy(
                hasNotificationPermission = PrayerNotificationHelper.hasPostNotificationPermission(app),
                canScheduleExactAlarms = PrayerNotificationHelper.canScheduleExactAlarms(app),
                nextNotificationEvent = nextEvent,
            )
        }
    }

    private fun mutateSettings(
        refreshWidgets: Boolean,
        rescheduleNotifications: Boolean = false,
        transform: (SheeshSettings) -> SheeshSettings,
    ) {
        val updated = transform(_uiState.value.settings)
        repository.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
        if (refreshWidgets) {
            PrayerWidgetProvider.refreshAllWidgets(getApplication())
        }
        if (rescheduleNotifications) {
            rescheduleNotificationsAndRefreshUi()
        }
    }
}
