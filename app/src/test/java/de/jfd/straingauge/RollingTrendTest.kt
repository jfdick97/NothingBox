package de.jfd.straingauge

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingTrendTest {
    private val sunday = LocalDate.of(2026, 12, 20)

    private fun entry(offset: Int, value: Double) =
        DayEntry(sunday.plusDays(offset.toLong()).toString(), value, null, value, null)

    @Test fun sundayEntryImmediatelyCompletesTheCurrentPeriod() {
        val older = (-13..-10).map { entry(it, 4.0) }
        val newer = (-3..-1).map { entry(it, 4.0) }
        val days = older + newer + entry(-14, 10.0) + entry(1, 10.0)
        assertEquals(0, assessTrends(days, sunday).assessedMetrics)

        val result = assessTrends(days + entry(0, 8.0), sunday)
        assertEquals(sunday.minusDays(13), result.start)
        assertEquals(sunday, result.end)
        assertEquals(2, result.assessedMetrics)
        assertEquals(listOf(MetricTrend(0, listOf(4.0, 5.0))), result.warnings)
        assertEquals(listOf(MetricTrend(2, listOf(4.0, 5.0))), result.improvements)
    }

    @Test fun periodsRollAcrossYearBoundaryWithoutAligningToMonday() {
        val today = LocalDate.of(2027, 1, 6)
        val days = (0L..13L).map { age ->
            val value = if (age <= 6) 3.0 else 5.0
            DayEntry(today.minusDays(age).toString(), value, 4.0, null, value)
        }
        val result = assessTrends(days, today)
        assertEquals(LocalDate.of(2026, 12, 24), result.start)
        assertEquals(today, result.end)
        assertEquals(3, result.assessedMetrics)
        assertEquals(listOf(MetricTrend(0, listOf(5.0, 3.0))), result.improvements)
        assertEquals(listOf(MetricTrend(3, listOf(5.0, 3.0))), result.warnings)
    }

    @Test fun smallDifferencesStayNeutralAndOldDatesExpire() {
        val days = (-13..-10).map { entry(it, 4.0) } + (-6..0).map { entry(it, 4.9) }
        val result = assessTrends(days, sunday)
        assertEquals(2, result.assessedMetrics)
        assertTrue(result.warnings.isEmpty() && result.improvements.isEmpty())
        assertEquals(0, assessTrends(days, sunday.plusDays(1)).assessedMetrics)
    }
}
