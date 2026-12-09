package dev.pambudi.sheesh.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.pambudi.sheesh.R
import dev.pambudi.sheesh.data.DaySchedule
import dev.pambudi.sheesh.data.NextPrayerInfo
import dev.pambudi.sheesh.data.PrayerKey
import dev.pambudi.sheesh.data.PrayerScheduleCalculator
import dev.pambudi.sheesh.data.SheeshSettings
import dev.pambudi.sheesh.data.WidgetStyle
import dev.pambudi.sheesh.data.WidgetTheme
import dev.pambudi.sheesh.ui.SheeshUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private enum class PreviewSize(val label: String) {
    S2X1("2×1"),
    S3X1("3×1"),
    S4X1("4×1"),
    S2X2("2×2"),
    S4X2("4×2"),
}

private data class PreviewColors(
    val header: Color,
    val body: Color,
    val fg: Color,
    val muted: Color,
    val accent: Color,
    val activeBg: Color,
    val activeStroke: Color,
    val pillBg: Color,
    val pillFg: Color,
    val pillRingRes: Int,
)

@Composable
fun WidgetStudioScreen(
    state: SheeshUiState,
    onSelectStyle: (WidgetStyle) -> Unit,
    onSelectTheme: (WidgetTheme) -> Unit,
    onChangeOpacity: (Int) -> Unit,
    onToggleHighlight: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    topContentPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    var previewSize by remember { mutableStateOf(PreviewSize.S4X1) }
    var sliderOpacity by remember(state.settings.widgetOpacityPercent) {
        mutableFloatStateOf(state.settings.widgetOpacityPercent.toFloat())
    }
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
    val schedule = remember(state.cache, today) { PrayerScheduleCalculator.findDay(state.cache, today) }
    val nextPrayer = remember(state.cache, zonedNow) { PrayerScheduleCalculator.findNextPrayer(state.cache, zonedNow) }
    val previewSettings = remember(state.settings, sliderOpacity) {
        state.settings.copy(widgetOpacityPercent = sliderOpacity.roundToInt())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = topContentPadding, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Pratinjau Widget",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Default 4×1 · Resizable",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PreviewSize.entries.forEach { item ->
                            PillChip(
                                label = item.label,
                                selected = previewSize == item,
                                onClick = { previewSize = item },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0E172E),
                                        Color(0xFF162749),
                                        Color(0xFF1F385C),
                                    ),
                                ),
                            )
                            .padding(horizontal = 12.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        WidgetLivePreview(
                            settings = previewSettings,
                            schedule = schedule,
                            nextPrayer = nextPrayer,
                            today = today,
                            size = previewSize,
                        )
                    }
                }
            }
        }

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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Gaya Widget",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PillChip(
                            label = "Ikon + Hijriah",
                            selected = state.settings.widgetStyle == WidgetStyle.ICON_HIJRI,
                            onClick = { onSelectStyle(WidgetStyle.ICON_HIJRI) },
                            modifier = Modifier.weight(1f),
                        )
                        PillChip(
                            label = "Minimalis + MASA",
                            selected = state.settings.widgetStyle == WidgetStyle.MINIMAL_MASEHI,
                            onClick = { onSelectStyle(WidgetStyle.MINIMAL_MASEHI) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Text(
                        text = "Tema Latar",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PillChip(
                            label = "Navy",
                            selected = state.settings.widgetTheme == WidgetTheme.NAVY_KHGT,
                            onClick = { onSelectTheme(WidgetTheme.NAVY_KHGT) },
                            modifier = Modifier.weight(1f),
                        )
                        PillChip(
                            label = "Wallpaper",
                            selected = state.settings.widgetTheme == WidgetTheme.MATERIAL_YOU,
                            onClick = { onSelectTheme(WidgetTheme.MATERIAL_YOU) },
                            modifier = Modifier.weight(1f),
                        )
                        PillChip(
                            label = "OLED",
                            selected = state.settings.widgetTheme == WidgetTheme.OLED_DARK,
                            onClick = { onSelectTheme(WidgetTheme.OLED_DARK) },
                            modifier = Modifier.weight(1f),
                        )
                        PillChip(
                            label = "Terang",
                            selected = state.settings.widgetTheme == WidgetTheme.LIGHT,
                            onClick = { onSelectTheme(WidgetTheme.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Opasitas Latar",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${sliderOpacity.roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = sliderOpacity,
                            onValueChange = { sliderOpacity = it },
                            onValueChangeFinished = { onChangeOpacity(sliderOpacity.roundToInt()) },
                            valueRange = 45f..100f,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sorot Sholat Berikutnya",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Otomatis bergeser tepat waktu lewat AlarmManager",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.settings.highlightActivePrayer,
                            onCheckedChange = onToggleHighlight,
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onPinWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add_widget),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Pasang Widget 4×1 ke Layar Utama",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PillChip(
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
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

@Composable
private fun WidgetLivePreview(
    settings: SheeshSettings,
    schedule: DaySchedule?,
    nextPrayer: NextPrayerInfo?,
    today: LocalDate,
    size: PreviewSize,
) {
    val alpha = settings.widgetOpacityPercent.coerceIn(45, 100) / 100f
    val colors = previewPalette(settings.widgetTheme, alpha)
    val isIcon = settings.widgetStyle == WidgetStyle.ICON_HIJRI
    val hijriCompact = schedule?.hijri?.takeIf { it.isNotBlank() }
        ?.let(PrayerScheduleCalculator::formatCompactHijri)
        ?: PrayerScheduleCalculator.formatMasehiDate(today)
    val masehiDate = PrayerScheduleCalculator.formatMasehiDate(today)
    val activeKey = if (settings.highlightActivePrayer) nextPrayer?.key else null

    when (size) {
        PreviewSize.S2X1 -> {
            Column(
                modifier = Modifier
                    .width(184.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.body)
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = settings.cityName,
                        color = colors.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = "KHGT", color = colors.muted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = nextPrayer?.key?.label ?: "Shubuh",
                            color = colors.fg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (nextPrayer != null) {
                                PrayerScheduleCalculator.formatCountdownText(nextPrayer.triggerEpochMillis)
                            } else {
                                "Siap"
                            },
                            color = colors.accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = nextPrayer?.timeText ?: "--:--",
                        color = colors.fg,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        PreviewSize.S3X1 -> {
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.header)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = settings.cityName,
                        color = colors.fg,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = if (isIcon) hijriCompact else PrayerScheduleCalculator.formatMasehiShortDate(today),
                        color = colors.muted,
                        fontSize = 9.sp,
                        maxLines = 1,
                    )
                }
                PreviewSixColumns(
                    schedule = schedule,
                    activeKey = activeKey,
                    colors = colors,
                    showIcons = isIcon,
                    useBoxHighlight = isIcon,
                    compact = true,
                )
            }
        }

        PreviewSize.S4X1 -> {
            val radius = if (isIcon) 16.dp else 24.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radius)),
            ) {
                if (isIcon) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.header)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = settings.cityName,
                                color = colors.fg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                                tint = colors.fg,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(13.dp),
                            )
                        }
                        Text(
                            text = hijriCompact,
                            color = colors.muted,
                            fontSize = 11.sp,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.header)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = settings.cityName,
                                color = colors.fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = masehiDate,
                                color = colors.muted,
                                fontSize = 10.5.sp,
                            )
                        }
                        MasaPillPreview(colors = colors)
                    }
                }

                PreviewSixColumns(
                    schedule = schedule,
                    activeKey = activeKey,
                    colors = colors,
                    showIcons = isIcon,
                    useBoxHighlight = isIcon,
                    compact = false,
                )
            }
        }

        PreviewSize.S2X2 -> {
            Column(
                modifier = Modifier
                    .width(190.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.header)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = settings.cityName,
                        color = colors.fg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isIcon) hijriCompact else masehiDate,
                        color = colors.muted,
                        fontSize = 9.5.sp,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.body)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PrayerKey.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            pair.forEach { key ->
                                val active = activeKey == key
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) colors.activeBg else Color(0x0DFFFFFF))
                                        .then(
                                            if (active) {
                                                Modifier.border(1.dp, colors.activeStroke, RoundedCornerShape(8.dp))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(text = key.label, color = colors.muted, fontSize = 9.5.sp)
                                    Text(
                                        text = schedule?.timeFor(key) ?: "--:--",
                                        color = if (active && !isIcon) colors.accent else colors.fg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        PreviewSize.S4X2 -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.header)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = settings.cityName,
                                color = colors.fg,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (isIcon) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = colors.fg,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(14.dp),
                                )
                            }
                        }
                        Text(
                            text = PrayerScheduleCalculator.formatMasehiFullDate(today),
                            color = colors.muted,
                            fontSize = 10.5.sp,
                        )
                    }
                    if (!isIcon) {
                        MasaPillPreview(colors = colors)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.header)
                        .padding(start = 14.dp, end = 14.dp, bottom = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = schedule?.hijri?.takeIf { it.isNotBlank() } ?: "KHGT Muhammadiyah",
                        color = colors.muted,
                        fontSize = 10.5.sp,
                    )
                    if (nextPrayer != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.18f))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "${nextPrayer.key.label} · ${
                                    PrayerScheduleCalculator.formatCountdownText(nextPrayer.triggerEpochMillis)
                                }",
                                color = colors.accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                PreviewSixColumns(
                    schedule = schedule,
                    activeKey = activeKey,
                    colors = colors,
                    showIcons = isIcon,
                    useBoxHighlight = isIcon,
                    compact = false,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.body)
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Imsak ${schedule?.imsak ?: "--:--"}",
                        color = colors.muted,
                        fontSize = 10.sp,
                    )
                    Text(
                        text = "Dhuha ${schedule?.dhuha ?: "--:--"}",
                        color = colors.muted,
                        fontSize = 10.sp,
                    )
                    Text(
                        text = if (schedule != null) "Elevasi ${schedule.elevation} m" else "KHGT",
                        color = colors.muted,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MasaPillPreview(colors: PreviewColors) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.pillBg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(colors.pillRingRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = "MASA",
            color = colors.pillFg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun PreviewSixColumns(
    schedule: DaySchedule?,
    activeKey: PrayerKey?,
    colors: PreviewColors,
    showIcons: Boolean,
    useBoxHighlight: Boolean,
    compact: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.body)
            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 5.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrayerKey.entries.forEach { key ->
            val active = activeKey == key
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (active && useBoxHighlight) {
                            Modifier
                                .background(colors.activeBg)
                                .border(1.dp, colors.activeStroke, RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = if (compact) 3.dp else 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (showIcons) {
                    Icon(
                        painter = painterResource(prayerIconRes(key)),
                        contentDescription = null,
                        tint = colors.fg,
                        modifier = Modifier.size(if (compact) 12.dp else 15.dp),
                    )
                }
                Text(
                    text = schedule?.timeFor(key) ?: "--:--",
                    color = if (active && !useBoxHighlight) colors.accent else colors.fg,
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = key.label,
                    color = colors.muted,
                    fontSize = if (compact) 8.sp else 9.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun previewPalette(theme: WidgetTheme, alpha: Float): PreviewColors = when (theme) {
    WidgetTheme.NAVY_KHGT -> PreviewColors(
        header = Color(0xFF233764).copy(alpha = alpha),
        body = Color(0xFF172445).copy(alpha = alpha),
        fg = Color.White,
        muted = Color(0xFFD6E2F8),
        accent = Color(0xFF43DB9A),
        activeBg = Color(0x18FFFFFF),
        activeStroke = Color(0xA6BACEF0),
        pillBg = Color.White,
        pillFg = Color(0xFF142244),
        pillRingRes = R.drawable.ic_masa_ring_dark,
    )

    WidgetTheme.MATERIAL_YOU -> {
        val context = LocalContext.current
        val headerBase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Color(ContextCompat.getColor(context, android.R.color.system_accent1_800))
        } else {
            Color(0xFF364468)
        }
        val bodyBase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Color(ContextCompat.getColor(context, android.R.color.system_accent1_900))
        } else {
            Color(0xFF242E4A)
        }
        val accentBase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Color(ContextCompat.getColor(context, android.R.color.system_accent1_200))
        } else {
            Color(0xFF8AB4F8)
        }
        PreviewColors(
            header = headerBase.copy(alpha = alpha),
            body = bodyBase.copy(alpha = alpha),
            fg = Color(0xFFEEF2FF),
            muted = Color(0xFFD2DCFC),
            accent = accentBase,
            activeBg = Color(0x24ADC6FF),
            activeStroke = Color(0xB8ADC6FF),
            pillBg = Color(0xFFD6E2FF),
            pillFg = Color(0xFF18294D),
            pillRingRes = R.drawable.ic_masa_ring_dark,
        )
    }

    WidgetTheme.OLED_DARK -> PreviewColors(
        header = Color(0xFF16181E).copy(alpha = alpha),
        body = Color(0xFF08090C).copy(alpha = alpha),
        fg = Color.White,
        muted = Color(0xFFC6CCD8),
        accent = Color(0xFF43DB9A),
        activeBg = Color(0x2443DB9A),
        activeStroke = Color(0xB843DB9A),
        pillBg = Color(0xFF1E232E),
        pillFg = Color.White,
        pillRingRes = R.drawable.ic_masa_ring,
    )

    WidgetTheme.LIGHT -> PreviewColors(
        header = Color(0xFFEEF3FC).copy(alpha = alpha),
        body = Color.White.copy(alpha = alpha),
        fg = Color(0xFF132142),
        muted = Color(0xFF516183),
        accent = Color(0xFF0F9D68),
        activeBg = Color(0x161A2B56),
        activeStroke = Color(0x781A2B56),
        pillBg = Color(0xFF1A2B56),
        pillFg = Color.White,
        pillRingRes = R.drawable.ic_masa_ring,
    )
}
