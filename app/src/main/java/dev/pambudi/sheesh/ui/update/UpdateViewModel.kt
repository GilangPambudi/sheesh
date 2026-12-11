package dev.pambudi.sheesh.ui.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pambudi.sheesh.BuildConfig
import dev.pambudi.sheesh.update.AppRelease
import dev.pambudi.sheesh.update.ChecksumMismatchException
import dev.pambudi.sheesh.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val release: AppRelease) : UpdateStatus
    data class WaitingPermission(val release: AppRelease) : UpdateStatus
    data class Downloading(val release: AppRelease, val percent: Int) : UpdateStatus
    data class Installing(val release: AppRelease) : UpdateStatus
    data class Failed(val message: String) : UpdateStatus
}

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val status: UpdateStatus = UpdateStatus.Idle,
    val dialogRelease: AppRelease? = null,
)

/** Cek pembaruan hanya saat diminta dari Setelan; tidak ada cek otomatis saat app dibuka. */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    @Volatile
    private var pausedSinceInstall = false

    fun check() {
        val busy = when (_uiState.value.status) {
            UpdateStatus.Checking, is UpdateStatus.Downloading, is UpdateStatus.Installing -> true
            else -> false
        }
        if (busy) return
        _uiState.update { it.copy(status = UpdateStatus.Checking, dialogRelease = null) }
        viewModelScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { Updater.latest() } }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { release ->
                        if (release != null && Updater.isNewer(release.version, state.currentVersion)) {
                            state.copy(status = UpdateStatus.Available(release), dialogRelease = release)
                        } else {
                            state.copy(status = UpdateStatus.UpToDate)
                        }
                    },
                    onFailure = {
                        state.copy(status = UpdateStatus.Failed("Gagal memeriksa pembaruan. Periksa koneksi internet."))
                    },
                )
            }
        }
    }

    fun openDialog() {
        val release = (_uiState.value.status as? UpdateStatus.Available)?.release ?: return
        _uiState.update { it.copy(dialogRelease = release) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialogRelease = null) }
    }

    fun canInstallPackages(): Boolean =
        getApplication<Application>().packageManager.canRequestPackageInstalls()

    /** Dipanggil saat pengguna diarahkan ke setelan izin "Instal aplikasi tak dikenal". */
    fun awaitInstallPermission(release: AppRelease) {
        _uiState.update { it.copy(status = UpdateStatus.WaitingPermission(release), dialogRelease = null) }
    }

    fun startDownload(release: AppRelease) {
        if (_uiState.value.isDebugBuild) return
        _uiState.update { it.copy(status = UpdateStatus.Downloading(release, 0), dialogRelease = null) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val apk = Updater.download(app, release) { percent ->
                        _uiState.update { it.copy(status = UpdateStatus.Downloading(release, percent)) }
                    }
                    _uiState.update { it.copy(status = UpdateStatus.Installing(release)) }
                    pausedSinceInstall = false
                    Updater.install(app, apk)
                }
            }
            result.onFailure { error ->
                val message = when (error) {
                    is ChecksumMismatchException -> "Checksum APK tidak cocok, pembaruan dibatalkan."
                    else -> if (_uiState.value.status is UpdateStatus.Installing) {
                        "Gagal membuka pemasang pembaruan."
                    } else {
                        "Gagal mengunduh pembaruan. Periksa koneksi internet."
                    }
                }
                _uiState.update { it.copy(status = UpdateStatus.Failed(message)) }
            }
        }
    }

    fun onPause() {
        if (_uiState.value.status is UpdateStatus.Installing) pausedSinceInstall = true
    }

    fun onResume() {
        when (val status = _uiState.value.status) {
            is UpdateStatus.WaitingPermission -> {
                if (canInstallPackages()) {
                    startDownload(status.release)
                } else {
                    _uiState.update { it.copy(status = UpdateStatus.Available(status.release)) }
                }
            }
            // Kembali dari layar pemasangan tanpa memasang (mis. dibatalkan): tawarkan lagi.
            is UpdateStatus.Installing -> if (pausedSinceInstall) {
                pausedSinceInstall = false
                _uiState.update { it.copy(status = UpdateStatus.Available(status.release)) }
            }
            else -> Unit
        }
    }
}
