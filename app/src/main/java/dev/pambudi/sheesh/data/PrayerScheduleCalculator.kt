package dev.pambudi.sheesh.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object PrayerScheduleCalculator {
    /** Terbit adalah batas akhir waktu Shubuh, bukan sholat, jadi tidak pernah jadi "sholat berikutnya". */
    val NEXT_PRAYER_CANDIDATES: List<PrayerKey> = PrayerKey.entries.filter { it != PrayerKey.TERBIT }

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val clockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private val indonesianMonths = arrayOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember",
    )

    private val indonesianShortMonths = arrayOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "Mei",
        "Jun",
        "Jul",
        "Agu",
        "Sep",
        "Okt",
        "Nov",
        "Des",
    )

    private val indonesianDays = arrayOf(
        "Senin",
        "Selasa",
        "Rabu",
        "Kamis",
        "Jumat",
        "Sabtu",
        "Ahad",
    )

    /**
     * Zona waktu kota dari API KHGT (mis. WITA = +8). Semua hitungan memakai zona kota, bukan zona HP,
     * supaya pengingat & hitung mundur tetap tepat walau kota dan HP beda zona.
     */
    fun cityZoneOrNull(cache: MonthCache?): ZoneId? =
        cache?.days?.firstOrNull()?.timezone
            ?.takeIf { it in -18..18 }
            ?.let { ZoneOffset.ofHours(it) }

    fun cityZone(cache: MonthCache?): ZoneId = cityZoneOrNull(cache) ?: ZoneId.systemDefault()

    fun cityNow(cache: MonthCache?, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime =
        now.withZoneSameInstant(cityZone(cache))

    fun cityToday(cache: MonthCache?, now: ZonedDateTime = ZonedDateTime.now()): LocalDate =
        cityNow(cache, now).toLocalDate()

    /** True kalau zona kota beda dengan zona HP saat ini (untuk menampilkan label WIB/WITA/WIT). */
    fun cityZoneDiffersFromDevice(cache: MonthCache?, now: Instant = Instant.now()): Boolean {
        val city = cityZoneOrNull(cache) ?: return false
        return city.rules.getOffset(now) != ZoneId.systemDefault().rules.getOffset(now)
    }

    fun todayIso(now: ZonedDateTime = ZonedDateTime.now()): String =
        now.toLocalDate().format(isoDateFormatter)

    fun yearMonthIso(now: ZonedDateTime = ZonedDateTime.now()): String =
        todayIso(now).take(7)

    fun findDay(cache: MonthCache?, date: LocalDate): DaySchedule? {
        if (cache == null) return null
        val key = date.format(isoDateFormatter)
        return cache.days.firstOrNull { it.date == key }
    }

    fun findNextPrayer(
        cache: MonthCache?,
        nowInput: ZonedDateTime = ZonedDateTime.now(),
    ): NextPrayerInfo? {
        val now = cityNow(cache, nowInput)
        val today = now.toLocalDate()
        val zone = now.zone
        val todaySchedule = findDay(cache, today) ?: return null
        for (prayer in NEXT_PRAYER_CANDIDATES) {
            val time = parseLocalTime(todaySchedule.timeFor(prayer)) ?: continue
            val candidate = ZonedDateTime.of(today, time, zone)
            if (candidate.isAfter(now)) {
                return NextPrayerInfo(
                    key = prayer,
                    timeText = todaySchedule.timeFor(prayer),
                    triggerEpochMillis = candidate.toInstant().toEpochMilli(),
                    isTomorrow = false,
                )
            }
        }
        val tomorrow = today.plusDays(1)
        val tomorrowSchedule = findDay(cache, tomorrow) ?: todaySchedule
        val subuhTime = parseLocalTime(tomorrowSchedule.subuh) ?: return null
        val trigger = ZonedDateTime.of(tomorrow, subuhTime, zone)
        return NextPrayerInfo(
            key = PrayerKey.SUBUH,
            timeText = tomorrowSchedule.subuh,
            triggerEpochMillis = trigger.toInstant().toEpochMilli(),
            isTomorrow = true,
        )
    }

    fun nextAlarmTriggerMillis(
        cache: MonthCache?,
        nowInput: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        val now = cityNow(cache, nowInput)
        val midnight = ZonedDateTime.of(
            now.toLocalDate().plusDays(1),
            LocalTime.of(0, 0, 5),
            now.zone,
        ).toInstant().toEpochMilli()
        val nextPrayer = findNextPrayer(cache, now)
        val prayerTick = nextPrayer?.let { it.triggerEpochMillis + 2_000L } ?: midnight
        return minOf(midnight, prayerTick)
    }

    fun collectNotificationEvents(
        cache: MonthCache?,
        settings: SheeshSettings,
        centerDate: LocalDate,
        zone: ZoneId,
    ): List<PrayerNotificationEvent> {
        if (!settings.notificationsEnabled) return emptyList()
        if (settings.enabledNotificationPrayers.isEmpty()) return emptyList()
        if (!settings.notifyBeforeEnabled && !settings.notifyAtPrayerEnabled && !settings.notifyAfterEnabled) {
            return emptyList()
        }
        if (cache == null) return emptyList()

        val todaySchedule = findDay(cache, centerDate)
        val yesterdayDate = centerDate.minusDays(1)
        val tomorrowDate = centerDate.plusDays(1)
        val dayPairs = buildList {
            findDay(cache, yesterdayDate)?.let { add(yesterdayDate to it) }
            todaySchedule?.let { add(centerDate to it) }
            val tomorrowSchedule = findDay(cache, tomorrowDate) ?: todaySchedule
            tomorrowSchedule?.let { add(tomorrowDate to it) }
        }
        if (dayPairs.isEmpty()) return emptyList()

        val beforeMinutes = settings.notifyBeforeMinutes.coerceIn(
            SheeshSettings.MIN_REMINDER_MINUTES,
            SheeshSettings.MAX_REMINDER_MINUTES,
        )
        val afterMinutes = settings.notifyAfterMinutes.coerceIn(
            SheeshSettings.MIN_REMINDER_MINUTES,
            SheeshSettings.MAX_REMINDER_MINUTES,
        )

        val events = mutableListOf<PrayerNotificationEvent>()
        for ((date, schedule) in dayPairs) {
            val scheduleDateIso = date.format(isoDateFormatter)
            for (prayer in PrayerKey.entries) {
                if (prayer !in settings.enabledNotificationPrayers) continue
                val rawTime = schedule.timeFor(prayer)
                val parsed = parseLocalTime(rawTime) ?: continue
                val baseDateTime = ZonedDateTime.of(date, parsed, zone)
                if (settings.notifyBeforeEnabled) {
                    val trigger = baseDateTime.minusMinutes(beforeMinutes.toLong())
                    events.add(
                        PrayerNotificationEvent(
                            prayer = prayer,
                            phase = PrayerReminderPhase.BEFORE,
                            prayerTimeText = rawTime,
                            offsetMinutes = beforeMinutes,
                            triggerEpochMillis = trigger.toInstant().toEpochMilli(),
                            scheduleDate = scheduleDateIso,
                        ),
                    )
                }
                if (settings.notifyAtPrayerEnabled) {
                    events.add(
                        PrayerNotificationEvent(
                            prayer = prayer,
                            phase = PrayerReminderPhase.AT_TIME,
                            prayerTimeText = rawTime,
                            offsetMinutes = 0,
                            triggerEpochMillis = baseDateTime.toInstant().toEpochMilli(),
                            scheduleDate = scheduleDateIso,
                        ),
                    )
                }
                if (settings.notifyAfterEnabled) {
                    val trigger = baseDateTime.plusMinutes(afterMinutes.toLong())
                    events.add(
                        PrayerNotificationEvent(
                            prayer = prayer,
                            phase = PrayerReminderPhase.AFTER,
                            prayerTimeText = rawTime,
                            offsetMinutes = afterMinutes,
                            triggerEpochMillis = trigger.toInstant().toEpochMilli(),
                            scheduleDate = scheduleDateIso,
                        ),
                    )
                }
            }
        }
        return events.sortedWith(
            compareBy<PrayerNotificationEvent>(
                { it.triggerEpochMillis },
                { it.prayer.ordinal },
                { it.phase.ordinal },
            ),
        )
    }

    fun findNextNotificationBatch(
        cache: MonthCache?,
        settings: SheeshSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): List<PrayerNotificationEvent> {
        val nowMillis = now.toInstant().toEpochMilli()
        val cityNow = cityNow(cache, now)
        val future = collectNotificationEvents(cache, settings, cityNow.toLocalDate(), cityNow.zone)
            .filter { it.triggerEpochMillis > nowMillis }
        val earliestMillis = future.firstOrNull()?.triggerEpochMillis ?: return emptyList()
        return future.filter { it.triggerEpochMillis == earliestMillis }
    }

    fun findNotificationEventsAt(
        cache: MonthCache?,
        settings: SheeshSettings,
        triggerEpochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<PrayerNotificationEvent> {
        val effectiveZone = cityZoneOrNull(cache) ?: zone
        val centerDate = Instant.ofEpochMilli(triggerEpochMillis).atZone(effectiveZone).toLocalDate()
        return collectNotificationEvents(cache, settings, centerDate, effectiveZone)
            .filter { it.triggerEpochMillis == triggerEpochMillis }
    }

    fun formatTriggerClock(
        triggerEpochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(triggerEpochMillis).atZone(zone).format(clockFormatter)

    fun formatNotificationSummary(
        event: PrayerNotificationEvent,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val clock = formatTriggerClock(event.triggerEpochMillis, zone)
        return when (event.phase) {
            PrayerReminderPhase.BEFORE -> "${event.offsetMinutes} mnt sebelum ${event.prayer.label} · $clock"
            PrayerReminderPhase.AT_TIME -> "Saat ${event.prayer.label} · $clock"
            PrayerReminderPhase.AFTER -> "${event.offsetMinutes} mnt sesudah ${event.prayer.label} · $clock"
        }
    }

    fun formatNotificationCopy(
        event: PrayerNotificationEvent,
        cityName: String,
        zoneLabel: String? = null,
    ): Pair<String, String> {
        val time = if (zoneLabel != null) "${event.prayerTimeText} $zoneLabel" else event.prayerTimeText
        val isTerbit = event.prayer == PrayerKey.TERBIT
        val title = when (event.phase) {
            PrayerReminderPhase.BEFORE -> "${event.offsetMinutes} menit lagi ${event.prayer.label}"
            PrayerReminderPhase.AT_TIME -> if (isTerbit) {
                "Waktu Terbit telah tiba"
            } else {
                "Waktunya sholat ${event.prayer.label}"
            }
            PrayerReminderPhase.AFTER -> "Sudah ${event.offsetMinutes} menit setelah ${event.prayer.label}"
        }
        val body = when (event.phase) {
            PrayerReminderPhase.BEFORE -> if (isTerbit) {
                "Waktu Terbit pukul $time · $cityName"
            } else {
                "Waktu sholat ${event.prayer.label} pukul $time · $cityName"
            }
            PrayerReminderPhase.AT_TIME -> "Pukul $time · $cityName"
            PrayerReminderPhase.AFTER -> if (isTerbit) {
                "Waktu Terbit pukul $time · $cityName"
            } else {
                "Waktu sholat ${event.prayer.label} pukul $time · $cityName"
            }
        }
        return title to body
    }

    fun formatMasehiDate(date: LocalDate = LocalDate.now()): String =
        "${date.dayOfMonth} ${indonesianMonths[date.monthValue - 1]} ${date.year}"

    fun formatMasehiShortDate(date: LocalDate = LocalDate.now()): String =
        "${date.dayOfMonth} ${indonesianShortMonths[date.monthValue - 1]} ${date.year}"

    fun formatMasehiFullDate(date: LocalDate = LocalDate.now()): String {
        val dayLabel = indonesianDays[date.dayOfWeek.value - 1]
        return "$dayLabel, ${formatMasehiDate(date)}"
    }

    fun formatCompactHijri(rawHijri: String): String =
        rawHijri.trim().removeSuffix(" H").removeSuffix("H").trim()

    fun shortTimezoneLabel(tz: Int): String = when (tz) {
        7 -> "WIB"
        8 -> "WITA"
        9 -> "WIT"
        else -> if (tz >= 0) "UTC+$tz" else "UTC$tz"
    }

    fun formatTimezoneLabel(tz: Int): String = when (tz) {
        7 -> "WIB (UTC+7)"
        8 -> "WITA (UTC+8)"
        9 -> "WIT (UTC+9)"
        else -> if (tz >= 0) "UTC+$tz" else "UTC$tz"
    }

    fun formatCountdownText(targetEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMinutes = ((targetEpochMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
        val hours = diffMinutes / 60L
        val minutes = diffMinutes % 60L
        return when {
            diffMinutes <= 0L -> "Sebentar lagi"
            hours == 0L -> "$minutes menit lagi"
            minutes == 0L -> "$hours jam lagi"
            else -> "$hours jam $minutes menit lagi"
        }
    }

    fun parseLocalTime(raw: String): LocalTime? {
        val parts = raw.trim().split(":")
        if (parts.size < 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    fun nowZoned(): ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
}
