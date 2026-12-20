package de.jfd.straingauge

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingTrendTest {
    private val sunday = LocalDate.of(2026, 12, 20)

    private fun entry(offset: Int, value: Double) =
        DayEntry(sunday.plusDays(offset.toLong()).toString(), value, null, value, null)

    private fun period(start: Int, value: Double) = (start..start + 3).map { entry(it, value) }

    @Test fun sundayEntryCompletesThreePeriodsAndOutsideDatesAreIgnored() {
        val days = period(-20, 4.0) + period(-13, 4.25) +
            (-3..-1).map { entry(it, 5.0) } + entry(-21, 10.0) + entry(1, 10.0)
        assertEquals(0, assessTrends(days, sunday).assessedMetrics)

        val result = assessTrends(days + entry(0, 5.0), sunday)
        assertEquals(sunday.minusDays(20), result.start)
        assertEquals(sunday, result.end)
        assertEquals(2, result.assessedMetrics)
        assertEquals(listOf(MetricTrend(0, listOf(4.0, 4.25, 5.0))), result.warnings)
        assertEquals(listOf(MetricTrend(2, listOf(4.0, 4.25, 5.0))), result.improvements)
    }

    @Test fun periodsRollAcrossYearBoundaryWithoutAligningToMonday() {
        val today = LocalDate.of(2027, 1, 6)
        val days = (0L..20L).map { age ->
            val value = when {
                age <= 6 -> 3.0
                age <= 13 -> 3.25
                else -> 4.0
            }
            DayEntry(today.minusDays(age).toString(), value, 4.0, null, value)
        }
        val result = assessTrends(days, today)
        assertEquals(LocalDate.of(2026, 12, 17), result.start)
        assertEquals(today, result.end)
        assertEquals(3, result.assessedMetrics)
        assertEquals(listOf(MetricTrend(0, listOf(4.0, 3.25, 3.0))), result.improvements)
        assertEquals(listOf(MetricTrend(3, listOf(4.0, 3.25, 3.0))), result.warnings)
    }

    @Test fun bothStepsAndOverallChangeMustMeetThresholds() {
        for ((a, b, c) in listOf(
            Triple(4.0, 4.5, 4.9), // less than one point overall
            Triple(4.0, 4.2, 6.0), // first step too small
            Triple(6.0, 4.2, 4.0), // second step too small
            Triple(4.0, 7.0, 6.0)  // reversal
        )) {
            val result = assessTrends(period(-20, a) + period(-13, b) + period(-6, c), sunday)
            assertEquals(2, result.assessedMetrics)
            assertTrue(result.warnings.isEmpty() && result.improvements.isEmpty())
        }
    }

    @Test fun eachPeriodNeedsFourDaysAndOldDatesExpire() {
        val days = period(-20, 4.0) + period(-12, 5.0) + period(-5, 6.0)
        assertEquals(2, assessTrends(days, sunday).assessedMetrics)
        for (index in listOf(0, 4, 8)) {
            assertEquals(0, assessTrends(days - days[index], sunday).assessedMetrics)
        }
        assertEquals(0, assessTrends(days, sunday.plusDays(1)).assessedMetrics)
    }
}
