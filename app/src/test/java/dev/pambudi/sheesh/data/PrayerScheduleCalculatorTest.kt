package dev.pambudi.sheesh.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerScheduleCalculatorTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    private val sampleCache = MonthCache(
        yearMonth = "2026-12",
        title = "Desember 2026",
        lat = -7.9771,
        lng = 112.6340,
        fetchedAtMillis = 0L,
        days = listOf(
            DaySchedule(
                date = "2026-12-09",
                dayName = "Rabu",
                hijri = "30 Jumadil Akhir 1448 H",
                imsak = "03:39",
                subuh = "03:49",
                terbit = "05:01",
                dhuha = "05:28",
                dzuhur = "11:24",
                ashar = "14:50",
                maghrib = "17:43",
                isya = "18:57",
                elevation = 451,
                timezone = 7,
            ),
            DaySchedule(
                date = "2026-12-10",
                dayName = "Kamis",
                hijri = "1 Rajab 1448 H",
                imsak = "03:40",
                subuh = "03:50",
                terbit = "05:02",
                dhuha = "05:29",
                dzuhur = "11:25",
                ashar = "14:51",
                maghrib = "17:44",
                isya = "18:58",
                elevation = 451,
                timezone = 7,
            ),
        ),
    )

    @Test
    fun findsNextPrayerDuringSameDay() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(15, 0), zone)
        val next = PrayerScheduleCalculator.findNextPrayer(sampleCache, now)
        assertNotNull(next)
        assertEquals(PrayerKey.MAGHRIB, next!!.key)
        assertEquals("17:43", next.timeText)
        assertFalse(next.isTomorrow)
    }

    @Test
    fun skipsTerbitAsNextPrayerAfterShubuh() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(4, 30), zone)
        val next = PrayerScheduleCalculator.findNextPrayer(sampleCache, now)
        assertNotNull(next)
        assertEquals(PrayerKey.DZUHUR, next!!.key)
        assertEquals("11:24", next.timeText)
    }

    @Test
    fun widgetAlarmSkipsTerbitAndTicksAtDhuhur() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(4, 30), zone)
        val alarmMillis = PrayerScheduleCalculator.nextAlarmTriggerMillis(sampleCache, now)
        val dhuhur = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(11, 24), zone)
            .toInstant().toEpochMilli()
        assertEquals(dhuhur + 2_000L, alarmMillis)
    }

    @Test
    fun usesCityTimezoneInsteadOfDeviceTimezone() {
        // Kota di WITA (UTC+8), HP di WIB (UTC+7). Dhuhur 12:00 WITA = 11:00 WIB.
        val witaCache = sampleCache.copy(
            days = sampleCache.days.map { it.copy(dzuhur = "12:00", timezone = 8) },
        )
        val deviceNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(10, 30), zone)
        val next = PrayerScheduleCalculator.findNextPrayer(witaCache, deviceNow)
        assertNotNull(next)
        assertEquals(PrayerKey.DZUHUR, next!!.key)
        val expected = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(11, 0), zone)
            .toInstant().toEpochMilli()
        assertEquals(expected, next.triggerEpochMillis)

        val afterDhuhur = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(11, 30), zone)
        assertEquals(PrayerKey.ASHAR, PrayerScheduleCalculator.findNextPrayer(witaCache, afterDhuhur)!!.key)
    }

    @Test
    fun cityTodayFollowsCityMidnight() {
        // 23:30 WIB = 00:30 WITA keesokan harinya.
        val witaCache = sampleCache.copy(days = sampleCache.days.map { it.copy(timezone = 8) })
        val deviceNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(23, 30), zone)
        assertEquals(LocalDate.of(2026, 12, 10), PrayerScheduleCalculator.cityToday(witaCache, deviceNow))
    }

    @Test
    fun addsZoneLabelToNotificationBodyOnlyWhenGiven() {
        val event = PrayerNotificationEvent(
            prayer = PrayerKey.DZUHUR,
            phase = PrayerReminderPhase.AT_TIME,
            prayerTimeText = "12:00",
            offsetMinutes = 0,
            triggerEpochMillis = 0L,
            scheduleDate = "2026-12-09",
        )
        assertEquals("Waktu Dhuhur telah tiba (12:00)", PrayerScheduleCalculator.formatNotificationCopy(event, "Makassar").second)
        assertEquals("Waktu Dhuhur telah tiba (12:00 WITA)", PrayerScheduleCalculator.formatNotificationCopy(event, "Makassar", "WITA").second)
    }

    @Test
    fun rollsOverToTomorrowSubuhAfterIsya() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(20, 30), zone)
        val next = PrayerScheduleCalculator.findNextPrayer(sampleCache, now)
        assertNotNull(next)
        assertEquals(PrayerKey.SUBUH, next!!.key)
        assertEquals("03:50", next.timeText)
        assertTrue(next.isTomorrow)
    }

    @Test
    fun formatsCompactHijriWithoutSuffix() {
        assertEquals(
            "30 Jumadil Akhir 1448",
            PrayerScheduleCalculator.formatCompactHijri("30 Jumadil Akhir 1448 H"),
        )
    }

    @Test
    fun schedulesMidnightBeforeTomorrowSubuh() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(21, 0), zone)
        val alarmMillis = PrayerScheduleCalculator.nextAlarmTriggerMillis(sampleCache, now)
        val expectedMidnight = ZonedDateTime.of(
            LocalDate.of(2026, 12, 10),
            LocalTime.of(0, 0, 5),
            zone,
        ).toInstant().toEpochMilli()
        assertEquals(expectedMidnight, alarmMillis)
    }

    @Test
    fun fallsBackToTodaySubuhWhenNextMonthDayMissing() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 10), LocalTime.of(21, 0), zone)
        val next = PrayerScheduleCalculator.findNextPrayer(sampleCache, now)
        assertNotNull(next)
        assertEquals(PrayerKey.SUBUH, next!!.key)
        assertEquals("03:50", next.timeText)
        assertTrue(next.isTomorrow)
    }

    @Test
    fun formatsCountdownAndTimezonesCleanly() {
        val base = 1_700_000_000_000L
        assertEquals("Sebentar lagi", PrayerScheduleCalculator.formatCountdownText(base + 10_000L, base))
        assertEquals("25 menit lagi", PrayerScheduleCalculator.formatCountdownText(base + 25 * 60_000L, base))
        assertEquals("2 jam lagi", PrayerScheduleCalculator.formatCountdownText(base + 120 * 60_000L, base))
        assertEquals("1 jam 15 menit lagi", PrayerScheduleCalculator.formatCountdownText(base + 75 * 60_000L, base))
        assertEquals("WIB (UTC+7)", PrayerScheduleCalculator.formatTimezoneLabel(7))
        assertEquals("WITA (UTC+8)", PrayerScheduleCalculator.formatTimezoneLabel(8))
        assertEquals("WIT (UTC+9)", PrayerScheduleCalculator.formatTimezoneLabel(9))
    }

    @Test
    fun rejectsMalformedTimeStrings() {
        assertNull(PrayerScheduleCalculator.parseLocalTime("--:--"))
        assertNull(PrayerScheduleCalculator.parseLocalTime("25:00"))
        assertNull(PrayerScheduleCalculator.parseLocalTime("12:99"))
        assertEquals(LocalTime.of(4, 15), PrayerScheduleCalculator.parseLocalTime("04:15"))
    }

    @Test
    fun returnsEmptyNotificationBatchWhenDisabledOrUnconfigured() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(10, 0), zone)
        val disabled = SheeshSettings(notificationsEnabled = false)
        assertTrue(PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, disabled, now).isEmpty())

        val noPhases = SheeshSettings(
            notificationsEnabled = true,
            notifyBeforeEnabled = false,
            notifyAtPrayerEnabled = false,
            notifyAfterEnabled = false,
        )
        assertTrue(PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, noPhases, now).isEmpty())

        val noPrayers = SheeshSettings(
            notificationsEnabled = true,
            enabledNotificationPrayers = emptySet(),
        )
        assertTrue(PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, noPrayers, now).isEmpty())
    }

    @Test
    fun schedulesBeforeAtAndAfterInChronologicalOrderWithCustomMinutes() {
        val settings = SheeshSettings(
            notificationsEnabled = true,
            notifyBeforeEnabled = true,
            notifyBeforeMinutes = 7,
            notifyAtPrayerEnabled = true,
            notifyAfterEnabled = true,
            notifyAfterMinutes = 23,
        )

        val beforeNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(17, 30), zone)
        val beforeBatch = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, settings, beforeNow)
        assertEquals(1, beforeBatch.size)
        assertEquals(PrayerKey.MAGHRIB, beforeBatch[0].prayer)
        assertEquals(PrayerReminderPhase.BEFORE, beforeBatch[0].phase)
        assertEquals(7, beforeBatch[0].offsetMinutes)
        assertEquals("17:36", PrayerScheduleCalculator.formatTriggerClock(beforeBatch[0].triggerEpochMillis, zone))

        val atNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(17, 36, 1), zone)
        val atBatch = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, settings, atNow)
        assertEquals(1, atBatch.size)
        assertEquals(PrayerKey.MAGHRIB, atBatch[0].prayer)
        assertEquals(PrayerReminderPhase.AT_TIME, atBatch[0].phase)
        assertEquals("17:43", PrayerScheduleCalculator.formatTriggerClock(atBatch[0].triggerEpochMillis, zone))

        val afterNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(17, 43, 1), zone)
        val afterBatch = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, settings, afterNow)
        assertEquals(1, afterBatch.size)
        assertEquals(PrayerKey.MAGHRIB, afterBatch[0].prayer)
        assertEquals(PrayerReminderPhase.AFTER, afterBatch[0].phase)
        assertEquals(23, afterBatch[0].offsetMinutes)
        assertEquals("18:06", PrayerScheduleCalculator.formatTriggerClock(afterBatch[0].triggerEpochMillis, zone))
    }

    @Test
    fun skipsTerbitByDefaultAndIncludesItWhenEnabled() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(4, 30), zone)
        val defaultFive = SheeshSettings(
            notificationsEnabled = true,
            notifyBeforeEnabled = false,
            notifyAtPrayerEnabled = true,
            notifyAfterEnabled = false,
        )
        val nextDefault = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, defaultFive, now)
        assertEquals(1, nextDefault.size)
        assertEquals(PrayerKey.DZUHUR, nextDefault[0].prayer)

        val withTerbit = defaultFive.copy(
            enabledNotificationPrayers = SheeshSettings.DEFAULT_NOTIFICATION_PRAYERS + PrayerKey.TERBIT,
        )
        val nextWithTerbit = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, withTerbit, now)
        assertEquals(1, nextWithTerbit.size)
        assertEquals(PrayerKey.TERBIT, nextWithTerbit[0].prayer)
    }

    @Test
    fun returnsAllCollidingEventsAtSameTriggerMinute() {
        val settings = SheeshSettings(
            notificationsEnabled = true,
            notifyBeforeEnabled = false,
            notifyAtPrayerEnabled = true,
            notifyAfterEnabled = true,
            notifyAfterMinutes = 72,
            enabledNotificationPrayers = setOf(PrayerKey.SUBUH, PrayerKey.TERBIT),
        )
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(4, 0), zone)
        val batch = PrayerScheduleCalculator.findNextNotificationBatch(sampleCache, settings, now)
        assertEquals(2, batch.size)
        assertEquals(PrayerKey.SUBUH, batch[0].prayer)
        assertEquals(PrayerReminderPhase.AFTER, batch[0].phase)
        assertEquals(PrayerKey.TERBIT, batch[1].prayer)
        assertEquals(PrayerReminderPhase.AT_TIME, batch[1].phase)

        val exactMatches = PrayerScheduleCalculator.findNotificationEventsAt(
            cache = sampleCache,
            settings = settings,
            triggerEpochMillis = batch[0].triggerEpochMillis,
            zone = zone,
        )
        assertEquals(2, exactMatches.size)
    }

    @Test
    fun handlesMidnightRolloverForBeforeSubuhAndAfterIsya() {
        val lateIsyaCache = MonthCache(
            yearMonth = "2026-12",
            title = "Desember 2026",
            lat = -7.9771,
            lng = 112.6340,
            fetchedAtMillis = 0L,
            days = listOf(
                sampleCache.days[0].copy(isya = "23:40"),
                sampleCache.days[1].copy(subuh = "00:30"),
            ),
        )
        val settings = SheeshSettings(
            notificationsEnabled = true,
            notifyBeforeEnabled = true,
            notifyBeforeMinutes = 40,
            notifyAtPrayerEnabled = false,
            notifyAfterEnabled = true,
            notifyAfterMinutes = 35,
            enabledNotificationPrayers = setOf(PrayerKey.SUBUH, PrayerKey.ISYA),
        )

        val nightNow = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(23, 45), zone)
        val beforeTomorrowSubuh = PrayerScheduleCalculator.findNextNotificationBatch(lateIsyaCache, settings, nightNow)
        assertEquals(1, beforeTomorrowSubuh.size)
        assertEquals(PrayerKey.SUBUH, beforeTomorrowSubuh[0].prayer)
        assertEquals(PrayerReminderPhase.BEFORE, beforeTomorrowSubuh[0].phase)
        assertEquals("2026-12-10", beforeTomorrowSubuh[0].scheduleDate)
        assertEquals("23:50", PrayerScheduleCalculator.formatTriggerClock(beforeTomorrowSubuh[0].triggerEpochMillis, zone))

        val pastMidnight = ZonedDateTime.of(LocalDate.of(2026, 12, 10), LocalTime.of(0, 5), zone)
        val afterYesterdayIsya = PrayerScheduleCalculator.findNextNotificationBatch(lateIsyaCache, settings, pastMidnight)
        assertEquals(1, afterYesterdayIsya.size)
        assertEquals(PrayerKey.ISYA, afterYesterdayIsya[0].prayer)
        assertEquals(PrayerReminderPhase.AFTER, afterYesterdayIsya[0].phase)
        assertEquals("2026-12-09", afterYesterdayIsya[0].scheduleDate)
        assertEquals("00:15", PrayerScheduleCalculator.formatTriggerClock(afterYesterdayIsya[0].triggerEpochMillis, zone))
    }

    @Test
    fun matchesMasaNotificationStyleForAshar() {
        val atAshar = PrayerNotificationEvent(
            prayer = PrayerKey.ASHAR,
            phase = PrayerReminderPhase.AT_TIME,
            prayerTimeText = "14:51",
            offsetMinutes = 0,
            triggerEpochMillis = 0L,
            scheduleDate = "2026-12-10",
        )
        val (title, body) = PrayerScheduleCalculator.formatNotificationCopy(atAshar, "Kota Malang")
        assertEquals("Waktu Ashar", title)
        assertEquals("Waktu Ashar telah tiba (14:51)", body)
    }

    @Test
    fun formatsNotificationCopyAndSummaryNaturally() {
        val beforeMaghrib = PrayerNotificationEvent(
            prayer = PrayerKey.MAGHRIB,
            phase = PrayerReminderPhase.BEFORE,
            prayerTimeText = "17:43",
            offsetMinutes = 10,
            triggerEpochMillis = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(17, 33), zone)
                .toInstant().toEpochMilli(),
            scheduleDate = "2026-12-09",
        )
        val (beforeTitle, beforeBody) = PrayerScheduleCalculator.formatNotificationCopy(beforeMaghrib, "Kota Malang")
        assertEquals("Waktu Magrib", beforeTitle)
        assertEquals("10 menit lagi waktu Magrib (17:43)", beforeBody)
        assertEquals(
            "10 mnt sebelum Magrib · 17:33",
            PrayerScheduleCalculator.formatNotificationSummary(beforeMaghrib, zone),
        )

        val atTerbit = PrayerNotificationEvent(
            prayer = PrayerKey.TERBIT,
            phase = PrayerReminderPhase.AT_TIME,
            prayerTimeText = "05:01",
            offsetMinutes = 0,
            triggerEpochMillis = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(5, 1), zone)
                .toInstant().toEpochMilli(),
            scheduleDate = "2026-12-09",
        )
        val (terbitTitle, terbitBody) = PrayerScheduleCalculator.formatNotificationCopy(atTerbit, "Kota Malang")
        assertEquals("Waktu Terbit", terbitTitle)
        assertEquals("Waktu Terbit telah tiba (05:01)", terbitBody)

        val afterSubuh = PrayerNotificationEvent(
            prayer = PrayerKey.SUBUH,
            phase = PrayerReminderPhase.AFTER,
            prayerTimeText = "03:49",
            offsetMinutes = 15,
            triggerEpochMillis = ZonedDateTime.of(LocalDate.of(2026, 12, 9), LocalTime.of(4, 4), zone)
                .toInstant().toEpochMilli(),
            scheduleDate = "2026-12-09",
        )
        val (afterTitle, afterBody) = PrayerScheduleCalculator.formatNotificationCopy(afterSubuh, "Kota Malang")
        assertEquals("Waktu Shubuh", afterTitle)
        assertEquals("Sudah 15 menit sejak waktu Shubuh (03:49)", afterBody)
    }
}
