package dev.pambudi.sheesh.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object PrayerScheduleCalculator {
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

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
        now: ZonedDateTime = ZonedDateTime.now(),
    ): NextPrayerInfo? {
        val today = now.toLocalDate()
        val zone = now.zone
        val todaySchedule = findDay(cache, today) ?: return null
        for (prayer in PrayerKey.entries) {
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
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        val midnight = ZonedDateTime.of(
            now.toLocalDate().plusDays(1),
            LocalTime.of(0, 0, 5),
            now.zone,
        ).toInstant().toEpochMilli()
        val nextPrayer = findNextPrayer(cache, now)
        val prayerTick = nextPrayer?.let { it.triggerEpochMillis + 2_000L } ?: midnight
        return minOf(midnight, prayerTick)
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
