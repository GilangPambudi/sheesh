package dev.pambudi.sheesh

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.sheesh.data.AppThemeMode
import dev.pambudi.sheesh.notification.PrayerNotificationHelper
import dev.pambudi.sheesh.ui.SheeshViewModel
import dev.pambudi.sheesh.ui.components.FloatingPillNavBar
import dev.pambudi.sheesh.ui.components.SheeshTab
import dev.pambudi.sheesh.ui.screens.ScheduleScreen
import dev.pambudi.sheesh.ui.screens.SettingsScreen
import dev.pambudi.sheesh.ui.screens.WidgetStudioScreen
import dev.pambudi.sheesh.ui.theme.SheeshTheme
import dev.pambudi.sheesh.ui.update.UpdateDialog
import dev.pambudi.sheesh.ui.update.UpdateSection
import dev.pambudi.sheesh.ui.update.UpdateViewModel
import dev.pambudi.sheesh.update.AppRelease
import dev.pambudi.sheesh.widget.PrayerWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: SheeshViewModel
    private lateinit var updateViewModel: UpdateViewModel

    private val requestLocationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onLocationPermissionResult(granted)
        }

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onNotificationPermissionResult(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application),
        )[SheeshViewModel::class.java]
        updateViewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application),
        )[UpdateViewModel::class.java]

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (state.settings.appThemeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(effectiveDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (effectiveDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (effectiveDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            SheeshTheme(
                palette = state.settings.appPalette,
                themeMode = state.settings.appThemeMode,
            ) {
                val tabs = remember { SheeshTab.entries }
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
                val scope = rememberCoroutineScope()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.statusMessage) {
                    val message = state.statusMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(message)
                    viewModel.clearStatusMessage()
                }

                Scaffold { innerPadding ->
                    val topContentPadding = innerPadding.calculateTopPadding() + 12.dp
                    Box(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            when (tabs[page]) {
                                SheeshTab.SCHEDULE -> ScheduleScreen(
                                    state = state,
                                    onRetry = { viewModel.syncSchedule(force = true) },
                                    onRefresh = { viewModel.syncSchedule(force = true) },
                                    topContentPadding = topContentPadding,
                                )

                                SheeshTab.WIDGET -> WidgetStudioScreen(
                                    state = state,
                                    onSelectStyle = viewModel::updateWidgetStyle,
                                    onSelectTheme = viewModel::updateWidgetTheme,
                                    onChangeOpacity = viewModel::updateWidgetOpacity,
                                    onToggleHighlight = viewModel::updateHighlightActive,
                                    onPinWidget = ::requestPinWidget,
                                    topContentPadding = topContentPadding,
                                )

                                SheeshTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onToggleAutoLocation = { enabled ->
                                        if (enabled && !viewModel.hasCoarseLocationPermission()) {
                                            requestLocationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        } else {
                                            viewModel.setAutoLocationEnabled(enabled)
                                        }
                                    },
                                    onRefreshLocation = {
                                        if (!viewModel.hasCoarseLocationPermission()) {
                                            requestLocationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        } else {
                                            viewModel.refreshLocationManually()
                                        }
                                    },
                                    onUpdateSearchQuery = viewModel::updateSearchQuery,
                                    onSubmitCitySearch = viewModel::submitCitySearch,
                                    onSelectCity = viewModel::selectManualCity,
                                    onToggleNotifications = { enabled ->
                                        if (
                                            enabled &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !viewModel.hasNotificationPermission()
                                        ) {
                                            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.setNotificationsEnabled(enabled)
                                        }
                                    },
                                    onToggleNotifyBefore = viewModel::setNotifyBeforeEnabled,
                                    onChangeBeforeMinutes = viewModel::setNotifyBeforeMinutes,
                                    onToggleNotifyAtPrayer = viewModel::setNotifyAtPrayerEnabled,
                                    onToggleNotifyAfter = viewModel::setNotifyAfterEnabled,
                                    onChangeAfterMinutes = viewModel::setNotifyAfterMinutes,
                                    onToggleNotificationPrayer = viewModel::toggleNotificationPrayer,
                                    onRequestExactAlarmPermission = ::openExactAlarmSettings,
                                    onOpenNotificationChannelSettings = ::openNotificationChannelSettings,
                                    onSendTestNotification = {
                                        if (
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !viewModel.hasNotificationPermission()
                                        ) {
                                            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.sendTestNotification()
                                        }
                                    },
                                    onSelectPalette = viewModel::updateAppPalette,
                                    onSelectThemeMode = viewModel::updateAppThemeMode,
                                    onForceSync = { viewModel.syncSchedule(force = true) },
                                    updateContent = {
                                        UpdateSection(
                                            state = updateState,
                                            onCheck = updateViewModel::check,
                                            onOpenDialog = updateViewModel::openDialog,
                                        )
                                    },
                                    topContentPadding = topContentPadding,
                                )
                            }
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 92.dp, start = 16.dp, end = 16.dp),
                        )

                        FloatingPillNavBar(
                            tabs = tabs,
                            pagePosition = pagerState.currentPage + pagerState.currentPageOffsetFraction,
                            onSelectTab = { index ->
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }

                updateState.dialogRelease?.let { release ->
                    UpdateDialog(
                        release = release,
                        isDebugBuild = updateState.isDebugBuild,
                        onUpdate = { startUpdate(release) },
                        onDismiss = updateViewModel::dismissDialog,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) {
            viewModel.onAppForeground()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::updateViewModel.isInitialized) {
            updateViewModel.onResume()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::updateViewModel.isInitialized) {
            updateViewModel.onPause()
        }
    }

    private fun startUpdate(release: AppRelease) {
        if (updateViewModel.canInstallPackages()) {
            updateViewModel.startDownload(release)
            return
        }
        // Android meminta izin "Instal aplikasi tak dikenal" sekali; alur lanjut di onResume.
        updateViewModel.awaitInstallPermission(release)
        viewModel.showMessage("Izinkan Sheesh memasang aplikasi sekali saja, lalu kembali")
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:$packageName"),
        )
        runCatching { startActivity(intent) }.onFailure { openAppDetailsSettings() }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:$packageName"),
            )
            runCatching { startActivity(intent) }.onFailure { openAppDetailsSettings() }
        } else {
            openAppDetailsSettings()
        }
    }

    private fun openNotificationChannelSettings() {
        PrayerNotificationHelper.ensureChannel(this)
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, PrayerNotificationHelper.CHANNEL_ID)
        }
        runCatching { startActivity(intent) }.onFailure { openAppDetailsSettings() }
    }

    private fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName"),
        )
        runCatching { startActivity(intent) }
    }

    private fun requestPinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, PrayerWidgetProvider::class.java)
        if (!manager.isRequestPinAppWidgetSupported) {
            viewModel.showMessage("Launcher belum mendukung pasang langsung; tambah manual lewat menu Widget")
            return
        }
        val accepted = manager.requestPinAppWidget(provider, null, null)
        if (!accepted) {
            viewModel.showMessage("Gagal memasang widget, coba tambah manual lewat layar utama")
        }
    }
}
