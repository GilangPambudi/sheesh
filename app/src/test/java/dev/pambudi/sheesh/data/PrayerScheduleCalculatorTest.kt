package dev.pambudi.sheesh.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
}
