package dev.pambudi.sheesh.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.pambudi.sheesh.BuildConfig
import dev.pambudi.sheesh.R
import dev.pambudi.sheesh.data.AppPalette
import dev.pambudi.sheesh.data.AppThemeMode
import dev.pambudi.sheesh.data.CitySearchResult
import dev.pambudi.sheesh.data.PrayerKey
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshSettings
import dev.pambudi.sheesh.ui.SheeshUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: SheeshUiState,
    onToggleAutoLocation: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onUpdateSearchQuery: (String) -> Unit,
    onSubmitCitySearch: () -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleNotifyBefore: (Boolean) -> Unit,
    onChangeBeforeMinutes: (Int) -> Unit,
    onToggleNotifyAtPrayer: (Boolean) -> Unit,
    onToggleNotifyAfter: (Boolean) -> Unit,
    onChangeAfterMinutes: (Int) -> Unit,
    onToggleNotificationPrayer: (PrayerKey) -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onOpenNotificationChannelSettings: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSelectPalette: (AppPalette) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onForceSync: () -> Unit,
    updateContent: @Composable () -> Unit = {},
    topContentPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    var showCitySheet by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = topContentPadding, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SettingsCard(title = "Lokasi Jadwal") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lokasi Otomatis (Hemat Daya)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%s (%.3f, %.3f)",
                                state.settings.cityName,
                                state.settings.lat,
                                state.settings.lng,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.settings.useAutoLocation,
                        onCheckedChange = onToggleAutoLocation,
                    )
                }

                if (state.settings.useAutoLocation) {
                    FilledTonalButton(
                        onClick = onRefreshLocation,
                        enabled = !state.isResolvingLocation,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_location),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isResolvingLocation) {
                                "Mencari lokasi..."
                            } else {
                                "Perbarui Lokasi Sekarang"
                            },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showCitySheet = true }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cari & Pilih Kota Manual",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Cari koordinat lewat API Search KHGT Muhammadiyah",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Cari",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Notifikasi Sholat") {
                val hasActivePhase = state.settings.notifyBeforeEnabled ||
                    state.settings.notifyAtPrayerEnabled ||
                    state.settings.notifyAfterEnabled
                val subtitle = when {
                    !state.settings.notificationsEnabled -> "Nonaktif · tidak ada notifikasi terjadwal"
                    !hasActivePhase -> "Aktif · pilih minimal satu fase pengingat di bawah"
                    state.settings.enabledNotificationPrayers.isEmpty() ->
                        "Aktif · pilih minimal satu waktu sholat di bawah"
                    state.nextNotificationEvent != null ->
                        "Berikutnya: ${PrayerScheduleCalculator.formatNotificationSummary(state.nextNotificationEvent)}"
                    else -> "Menunggu sinkronisasi jadwal KHGT"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = "Pengingat Waktu Sholat",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.settings.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                    )
                }

                if (state.settings.notificationsEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !state.canScheduleExactAlarms) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Izinkan Alarm & Pengingat agar notifikasi masuk tepat waktu saat HP tidur.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onRequestExactAlarmPermission),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "Izinkan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NotificationPhaseToggleRow(
                            title = "Sebelum sholat",
                            subtitle = "${state.settings.notifyBeforeMinutes} menit sebelum waktu tiba",
                            checked = state.settings.notifyBeforeEnabled,
                            onCheckedChange = onToggleNotifyBefore,
                        )
                        if (state.settings.notifyBeforeEnabled) {
                            MinuteOffsetEditor(
                                minutes = state.settings.notifyBeforeMinutes,
                                presets = listOf(5, 10, 15, 30),
                                onChangeMinutes = onChangeBeforeMinutes,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    NotificationPhaseToggleRow(
                        title = "Saat sholat tiba",
                        subtitle = "Tepat ketika masuk waktu sholat",
                        checked = state.settings.notifyAtPrayerEnabled,
                        onCheckedChange = onToggleNotifyAtPrayer,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NotificationPhaseToggleRow(
                            title = "Sesudah sholat",
                            subtitle = "${state.settings.notifyAfterMinutes} menit setelah waktu tiba",
                            checked = state.settings.notifyAfterEnabled,
                            onCheckedChange = onToggleNotifyAfter,
                        )
                        if (state.settings.notifyAfterEnabled) {
                            MinuteOffsetEditor(
                                minutes = state.settings.notifyAfterMinutes,
                                presets = listOf(10, 15, 20, 30),
                                onChangeMinutes = onChangeAfterMinutes,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Waktu Sholat Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PrayerKey.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowItems.forEach { prayer ->
                                    SettingsPillOption(
                                        label = prayer.label,
                                        selected = prayer in state.settings.enabledNotificationPrayers,
                                        onClick = { onToggleNotificationPrayer(prayer) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onSendTestNotification,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Tes Notifikasi")
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationChannelSettings,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Atur Suara")
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Tampilan Aplikasi") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Palet Warna",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsPillOption(
                            label = "Navy KHGT",
                            selected = state.settings.appPalette == AppPalette.NAVY_KHGT,
                            onClick = { onSelectPalette(AppPalette.NAVY_KHGT) },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsPillOption(
                            label = "Ikuti Wallpaper",
                            selected = state.settings.appPalette == AppPalette.WALLPAPER,
                            onClick = { onSelectPalette(AppPalette.WALLPAPER) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mode Tema",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsPillOption(
                            label = "Sistem",
                            selected = state.settings.appThemeMode == AppThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsPillOption(
                            label = "Terang",
                            selected = state.settings.appThemeMode == AppThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsPillOption(
                            label = "Gelap",
                            selected = state.settings.appThemeMode == AppThemeMode.DARK,
                            onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Cache & Efisiensi Baterai") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cache Jadwal Bulanan",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (state.cache != null) {
                                "${state.cache.title} (${state.cache.days.size} hari tersimpan offline)"
                            } else {
                                "Belum ada cache tersimpan"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onForceSync,
                        enabled = !state.isSyncing,
                        shape = CircleShape,
                    ) {
                        Text(if (state.isSyncing) "Memuat..." else "Sinkron")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Mode Hemat Daya Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = if (state.settings.notificationsEnabled) {
                            "0 background service, alarm terjadwal otomatis untuk widget & pengingat tanpa polling menit-an, countdown native launcher, dan lokasi coarse hanya saat dibuka."
                        } else {
                            "0 background service, 7× alarm per hari untuk pindah sorotan waktu sholat, countdown native launcher, dan lokasi coarse hanya saat dibuka."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            runCatching { uriHandler.openUri("https://github.com/GilangPambudi/sheesh") }
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Sumber: KHGT Muhammadiyah",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            SettingsCard(title = "Pembaruan Aplikasi") {
                updateContent()
            }
        }
    }

    if (showCitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onUpdateSearchQuery,
                        placeholder = { Text("Cari kota, misal Malang atau Yogyakarta") },
                        singleLine = true,
                        shape = CircleShape,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitCitySearch() }),
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = onSubmitCitySearch,
                        enabled = !state.isSearchingCity,
                        shape = CircleShape,
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text("Cari")
                    }
                }

                if (state.isSearchingCity) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator()
                    }
                } else if (state.searchError != null) {
                    Text(
                        text = state.searchError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else if (state.searchResults.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.searchResults) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable {
                                        onSelectCity(item)
                                        showCitySheet = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_location),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.shortName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Ketik nama kota atau kabupaten lalu tekan Cari.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPhaseToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun MinuteOffsetEditor(
    minutes: Int,
    presets: List<Int>,
    onChangeMinutes: (Int) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var textValue by remember { mutableStateOf(minutes.toString()) }

    LaunchedEffect(minutes) {
        val parsed = textValue.toIntOrNull()
        if (parsed != minutes) {
            textValue = minutes.toString()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MinuteStepButton(
                label = "−",
                enabled = minutes > SheeshSettings.MIN_REMINDER_MINUTES,
                onClick = {
                    val next = (minutes - 1).coerceAtLeast(SheeshSettings.MIN_REMINDER_MINUTES)
                    textValue = next.toString()
                    onChangeMinutes(next)
                },
            )
            OutlinedTextField(
                value = textValue,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    val parsed = digits.toIntOrNull()
                    if (parsed != null && parsed >= SheeshSettings.MIN_REMINDER_MINUTES) {
                        val clamped = parsed.coerceAtMost(SheeshSettings.MAX_REMINDER_MINUTES)
                        textValue = if (parsed > SheeshSettings.MAX_REMINDER_MINUTES) {
                            clamped.toString()
                        } else {
                            digits
                        }
                        onChangeMinutes(clamped)
                    } else {
                        textValue = digits
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                ),
                suffix = {
                    Text(
                        text = "menit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val parsed = textValue.toIntOrNull()
                        val normalized = (parsed ?: minutes).coerceIn(
                            SheeshSettings.MIN_REMINDER_MINUTES,
                            SheeshSettings.MAX_REMINDER_MINUTES,
                        )
                        textValue = normalized.toString()
                        onChangeMinutes(normalized)
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused) {
                            val parsed = textValue.toIntOrNull()
                            val normalized = (parsed ?: minutes).coerceIn(
                                SheeshSettings.MIN_REMINDER_MINUTES,
                                SheeshSettings.MAX_REMINDER_MINUTES,
                            )
                            textValue = normalized.toString()
                            if (normalized != minutes) {
                                onChangeMinutes(normalized)
                            }
                        }
                    },
            )
            MinuteStepButton(
                label = "+",
                enabled = minutes < SheeshSettings.MAX_REMINDER_MINUTES,
                onClick = {
                    val next = (minutes + 1).coerceAtMost(SheeshSettings.MAX_REMINDER_MINUTES)
                    textValue = next.toString()
                    onChangeMinutes(next)
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { preset ->
                SettingsPillOption(
                    label = "$preset mnt",
                    selected = minutes == preset,
                    onClick = {
                        textValue = preset.toString()
                        onChangeMinutes(preset)
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MinuteStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (enabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    Surface(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = fg,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun SettingsPillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = border,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
