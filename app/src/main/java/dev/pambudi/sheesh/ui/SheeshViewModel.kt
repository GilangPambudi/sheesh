package dev.pambudi.sheesh.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pambudi.sheesh.data.AppPalette
import dev.pambudi.sheesh.data.AppThemeMode
import dev.pambudi.sheesh.data.CitySearchResult
import dev.pambudi.sheesh.data.LocationResolver
import dev.pambudi.sheesh.data.MonthCache
import dev.pambudi.sheesh.data.PrayerRepository
import dev.pambudi.sheesh.data.SheeshPrefs
import dev.pambudi.sheesh.data.SheeshSettings
import dev.pambudi.sheesh.data.WidgetStyle
import dev.pambudi.sheesh.data.WidgetTheme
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
)

class SheeshViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SheeshPrefs(application)
    private val repository = PrayerRepository(prefs)
    private val locationResolver = LocationResolver(application)

    private val _uiState = MutableStateFlow(
        SheeshUiState(
            settings = repository.getSettings(),
            cache = repository.getMonthCache(),
        ),
    )
    val uiState: StateFlow<SheeshUiState> = _uiState.asStateFlow()

    init {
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
                _uiState.update {
                    it.copy(
                        cache = fresh,
                        isSyncing = false,
                        errorMessage = null,
                        statusMessage = if (force) "Jadwal bulan ${fresh.title} diperbarui" else null,
                    )
                }
                PrayerWidgetProvider.refreshAllWidgets(getApplication())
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
        mutateSettings(refreshWidgets = true) {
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
        mutateSettings(refreshWidgets = true) {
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

    private fun mutateSettings(
        refreshWidgets: Boolean,
        transform: (SheeshSettings) -> SheeshSettings,
    ) {
        val updated = transform(_uiState.value.settings)
        repository.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
        if (refreshWidgets) {
            PrayerWidgetProvider.refreshAllWidgets(getApplication())
        }
    }
}
