package dev.pambudi.sheesh.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pambudi.sheesh.R
import dev.pambudi.sheesh.data.DaySchedule
import dev.pambudi.sheesh.data.NextPrayerInfo
import dev.pambudi.sheesh.data.PrayerKey
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.ui.SheeshUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScheduleScreen(
    state: SheeshUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    topContentPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val zonedNow = remember(nowMillis) {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    }
    val today = PrayerScheduleCalculator.cityToday(state.cache, zonedNow)
    val zoneLabel = if (PrayerScheduleCalculator.cityZoneDiffersFromDevice(state.cache)) {
        todayScheduleZoneLabel(state)
    } else {
        null
    }
    val todaySchedule = remember(state.cache, today) {
        PrayerScheduleCalculator.findDay(state.cache, today)
    }
    val nextPrayer = remember(state.cache, zonedNow) {
        PrayerScheduleCalculator.findNextPrayer(state.cache, zonedNow)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = topContentPadding, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ExpressiveHeroCard(
                cityName = state.settings.cityName,
                zoneLabel = zoneLabel,
                isAutoLocation = state.settings.useAutoLocation,
                masehiFull = PrayerScheduleCalculator.formatMasehiFullDate(today),
                hijriText = todaySchedule?.hijri?.takeIf { it.isNotBlank() } ?: "KHGT Muhammadiyah",
                nextPrayer = nextPrayer,
                nowMillis = nowMillis,
                isSyncing = state.isSyncing,
                onRefresh = onRefresh,
            )
        }

        if (state.isSyncing && todaySchedule == null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LoadingIndicator()
                        Text(
                            text = "Mengambil jadwal sebulan dari KHGT Muhammadiyah...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (state.errorMessage != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = onRetry,
                            shape = CircleShape,
                        ) {
                            Text("Coba lagi")
                        }
                    }
                }
            }
        }

        if (todaySchedule != null) {
            item {
                PrayerListCard(
                    schedule = todaySchedule,
                    nextPrayer = nextPrayer,
                )
            }
        }
    }
}

@Composable
private fun ExpressiveHeroCard(
    cityName: String,
    zoneLabel: String?,
    isAutoLocation: Boolean,
    masehiFull: String,
    hijriText: String,
    nextPrayer: NextPrayerInfo?,
    nowMillis: Long,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF21376A), Color(0xFF132042)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x22FFFFFF),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_location),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = buildString {
                                append(cityName)
                                if (zoneLabel != null) append(" · $zoneLabel")
                                if (isAutoLocation) append(" · Otomatis")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "KHGT",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD6E2F8),
                    )
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isSyncing, onClick = onRefresh),
                        shape = CircleShape,
                        color = Color(0x22FFFFFF),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = "Perbarui jadwal",
                                tint = if (isSyncing) Color(0x73FFFFFF) else Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (nextPrayer?.isTomorrow == true) "BESOK" else "BERIKUTNYA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF43DB9A),
                        letterSpacing = 1.1.sp,
                    )
                    Text(
                        text = nextPrayer?.key?.label ?: "Memuat",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = nextPrayer?.timeText ?: "--:--",
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White,
                    )
                    if (nextPrayer != null) {
                        Text(
                            text = PrayerScheduleCalculator.formatCountdownText(
                                nextPrayer.triggerEpochMillis,
                                nowMillis,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6E4FC),
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0x24FFFFFF))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = masehiFull,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDCE6FA),
                )
                Text(
                    text = hijriText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDCE6FA),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun PrayerListCard(
    schedule: DaySchedule,
    nextPrayer: NextPrayerInfo?,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Jadwal Hari Ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = PrayerScheduleCalculator.formatTimezoneLabel(schedule.timezone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(2.dp))

            PrayerKey.entries.forEach { key ->
                val isNext = nextPrayer != null && !nextPrayer.isTomorrow && nextPrayer.key == key
                PrayerRowItem(
                    label = key.label,
                    time = schedule.timeFor(key),
                    iconRes = prayerIconRes(key),
                    isNext = isNext,
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ExtraInfoItem(label = "Imsak", value = schedule.imsak)
                ExtraInfoItem(label = "Dhuha", value = schedule.dhuha)
                ExtraInfoItem(label = "Elevasi", value = "${schedule.elevation} m")
            }
        }
    }
}

@Composable
private fun PrayerRowItem(
    label: String,
    time: String,
    @DrawableRes iconRes: Int,
    isNext: Boolean,
) {
    val containerColor = if (isNext) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (isNext) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
            )
            if (isNext) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = "Berikutnya",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Text(
            text = time,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = contentColor,
        )
    }
}

@Composable
private fun ExtraInfoItem(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@DrawableRes
fun prayerIconRes(key: PrayerKey): Int = when (key) {
    PrayerKey.SUBUH -> R.drawable.ic_prayer_subuh
    PrayerKey.TERBIT -> R.drawable.ic_prayer_terbit
    PrayerKey.DZUHUR -> R.drawable.ic_prayer_dzuhur
    PrayerKey.ASHAR -> R.drawable.ic_prayer_ashar
    PrayerKey.MAGHRIB -> R.drawable.ic_prayer_maghrib
    PrayerKey.ISYA -> R.drawable.ic_prayer_isya
}

private fun todayScheduleZoneLabel(state: SheeshUiState): String? =
    state.cache?.days?.firstOrNull()?.timezone?.let(PrayerScheduleCalculator::shortTimezoneLabel)
