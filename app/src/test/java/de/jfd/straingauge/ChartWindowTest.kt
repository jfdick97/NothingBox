package de.jfd.straingauge

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class ChartWindowTest {
    private val first = LocalDate.of(2026, 1, 1)
    private val today = first.plusDays(199)
    private val archive = listOf(today, first) // Intentionally unsorted.

    @Test fun fixedWindowLengthsAndLatestDefault() {
        for (period in listOf(30, 60, 90)) {
            val window = chartWindow(archive, today, period, 0f)
            assertEquals(period.toLong(), ChronoUnit.DAYS.between(window.start, window.end) + 1)
            assertEquals(today, window.end)
            assertEquals((200 - period).toFloat(), window.maxOffsetDays, 0f)
        }
    }

    @Test fun panningKeepsLengthAndClampsAtActualArchive() {
        val middle = chartWindow(archive, today, 60, 50f)
        assertEquals(today.minusDays(50), middle.end)
        assertEquals(middle.end.minusDays(59), middle.start)
        val oldest = chartWindow(archive, today, 60, Float.MAX_VALUE)
        assertEquals(first, oldest.start)
        assertEquals(first.plusDays(59), oldest.end)
        assertEquals(today, chartWindow(archive, today, 60, -100f).end)
    }

    @Test fun weekAndMarkerRulesIncludeThresholdExactly() {
        assertTrue(chartWindow(archive, today, 30, 0f).showWeeks)
        assertTrue(chartWindow(archive, today, 60, 0f).showWeeks)
        assertFalse(chartWindow(archive, today, 90, 0f).showWeeks)
        assertFalse(chartWindow(archive, today, 90, 0f).showPoints)
        for (days in listOf(1, 28, 60, 61, 90, 200)) {
            val last = first.plusDays(days - 1L)
            val window = chartWindow(listOf(first, last), last, 0, 0f)
            assertEquals(days <= 60, window.showWeeks)
            assertEquals(days <= 60, window.showPoints)
            assertEquals(0f, window.maxOffsetDays, 0f)
        }
    }

    @Test fun shortOrEmptyArchivesCannotBePanned() {
        assertEquals(0f, chartWindow(emptyList(), today, 30, 100f).maxOffsetDays, 0f)
        assertEquals(0f, chartWindow(listOf(today.minusDays(5), today), today, 60, 100f).offsetDays, 0f)
    }

    @Test fun allUsesFullCalendarSpanIncludingTodayAndFutureRecords() {
        val future = today.plusDays(7)
        val window = chartWindow(listOf(first, future), today, 0, 100f)
        assertEquals(first, window.start)
        assertEquals(future, window.end)
        assertEquals(today, chartWindow(listOf(first), today, 0, 0f).end)
    }

    @Test fun mondayDividersCrossMonthAndYearBoundaries() {
        val start = LocalDate.of(2026, 12, 27) // Sunday.
        val end = LocalDate.of(2027, 1, 12)
        val weeks = weekStarts(start, end)
        assertEquals(listOf(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 11)), weeks)
        assertTrue(weeks.all { it.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(listOf(weeks.first()), weekStarts(weeks.first(), weeks.first()))
    }

    @Test fun restoredFourWeekSelectionMigratesToThirtyDays() {
        assertEquals(30, normalizedChartPeriod(28))
        assertEquals(chartWindow(archive, today, 30, 20f), chartWindow(archive, today, 28, 20f))
    }

    @Test fun oneYearLimitStillReachesOldestDayAcrossLeapYear() {
        val latest = LocalDate.of(2028, 12, 31)
        val dates = listOf(first, latest)
        val recent = chartWindow(dates, latest, 0, 0f)
        assertEquals(364L, ChronoUnit.DAYS.between(recent.start, recent.end))
        assertEquals(latest, recent.end)
        assertTrue(recent.maxOffsetDays > 365f)
        val oldest = chartWindow(dates, latest, 0, Float.MAX_VALUE)
        assertEquals(first, oldest.start)
        assertEquals(first.plusDays(364), oldest.end)
        assertEquals(0f, chartWindow(listOf(first), first.plusDays(364), 0, 0f).maxOffsetDays, 0f)
        assertEquals(1f, chartWindow(listOf(first), first.plusDays(365), 0, 0f).maxOffsetDays, 0f)
    }

    @Test fun monthlyTicksAndLocalizedLabels() {
        val dec = LocalDate.of(2026, 12, 1)
        val jan = dec.plusMonths(1)
        assertEquals(listOf(dec, jan), monthStarts(dec.minusDays(1), jan))
        assertEquals(listOf(jan), monthStarts(dec.plusDays(1), jan))
        assertEquals("Dez 26", axisLabel(dec, false, Locale.GERMAN))
        assertEquals("Jan 27", axisLabel(jan, false, Locale.ENGLISH))
        assertEquals("04.01.", axisLabel(jan.plusDays(3), true, Locale.GERMAN))
        assertEquals("01/04", axisLabel(jan.plusDays(3), true, Locale.ENGLISH))
    }

    @Test fun fractionalMotionIsContinuousAcrossSummaryDateChanges() {
        for (offset in listOf(0f, 0.1f, 0.49f, 0.5f, 0.51f, 1.25f)) {
            val window = chartWindow(archive, today, 30, offset)
            val rounded = ChronoUnit.DAYS.between(window.end, today).toFloat()
            val scale = ChartScale(window.start, window.end, offset - rounded, 290f)
            assertEquals(90f + offset * 10f, scale.x(today.minusDays(20).toEpochDay().toDouble()), 0.001f)
        }
    }
}
