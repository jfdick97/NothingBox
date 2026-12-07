package de.jfd.straingauge

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class BinomialSmoothingTest {
    private val start = LocalDate.of(2026, 11, 1)
    private fun entries(values: List<Double?>) = values.mapIndexed { index, value ->
        DayEntry(start.plusDays(index.toLong()).toString(), value, value, value, value)
    }
    private fun smooth(values: List<Double?>, width: Int) =
        binomialSmoothing(entries(values), width) { it.demands }

    @Test fun threeDayKernelAndPopulationSpread() {
        val point = smooth(listOf(2.0, 8.0, 2.0), 3).single()
        assertEquals(5.0, point.mean, 1e-12)
        assertEquals(3.0, point.deviation, 1e-12)
        assertEquals(start.toEpochDay() + 1.0, point.epochDay, 0.0)
    }

    @Test fun constantsIncludingZeroHaveNoSpreadForEveryWidth() {
        for (width in listOf(3, 7, 10, 14)) {
            for (value in listOf(0.0, 5.0, 10.0)) {
                val points = smooth(List(14) { value }, width)
                assertEquals(14 - width + 1, points.size)
                points.forEach {
                    assertEquals(value, it.mean, 1e-12)
                    assertEquals(0.0, it.deviation, 1e-12)
                }
            }
        }
    }

    @Test fun sevenDayImpulseUsesPascalWeights() {
        val values = listOf(0.0, 0.0, 0.0, 10.0, 0.0, 0.0, 0.0)
        assertEquals(10.0 * 20.0 / 64.0, smooth(values, 7).single().mean, 1e-12)
    }

    @Test fun evenWindowIsCenteredBetweenDays() {
        val point = smooth((0..9).map { it.toDouble() }, 10).single()
        assertEquals(start.toEpochDay() + 4.5, point.epochDay, 0.0)
        assertEquals(4.5, point.mean, 1e-12)
        assertEquals(1.5, point.deviation, 1e-12)
    }

    @Test fun missingDatesAndNullValuesInvalidateSameWindows() {
        val all = entries(List(9) { 5.0 })
        val missingDate = binomialSmoothing(all.filterIndexed { i, _ -> i != 4 }, 3) { it.demands }
        val missingValue = smooth(List(9) { if (it == 4) null else 5.0 }, 3)
        assertEquals(missingDate, missingValue)
        assertEquals(listOf(1.0, 2.0, 6.0, 7.0), missingDate.map { it.epochDay - start.toEpochDay() })
    }

    @Test fun emptyShortAndNonFiniteWindowsAreExcluded() {
        assertTrue(smooth(emptyList(), 3).isEmpty())
        assertTrue(smooth(listOf(1.0, 2.0), 3).isEmpty())
        assertTrue(smooth(listOf(1.0, Double.NaN, 2.0), 3).isEmpty())
        assertTrue(smooth(listOf(1.0, Double.POSITIVE_INFINITY, 2.0), 3).isEmpty())
    }

    @Test fun inputOrderDoesNotChangeResults() {
        val days = entries(List(15) { it.toDouble() / 2 })
        assertEquals(binomialSmoothing(days, 7) { it.demands },
            binomialSmoothing(days.reversed(), 7) { it.demands })
    }

    @Test fun stressIndexRequiresAllFourValues() {
        val days = entries(List(3) { 5.0 }).mapIndexed { i, day ->
            if (i == 1) day.copy(energy = null) else day
        }
        assertTrue(binomialSmoothing(days, 3) { it.stressIndex() }.isEmpty())
        assertEquals(1, binomialSmoothing(days, 3) { it.demands }.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unsupportedWidthsAreRejected() { smooth(List(5) { 5.0 }, 5) }

    @Test fun displayPeriodDoesNotChangeMeansAtItsEdges() {
        val all = entries(List(80) { (it % 11).toDouble() })
        val visibleStart = start.plusDays(20)
        val visibleEnd = visibleStart.plusDays(27)
        for (width in listOf(3, 7, 10, 14)) {
            val actual = binomialSmoothingForPeriod(all, width, visibleStart, visibleEnd) { it.demands }
            val expected = binomialSmoothing(all, width) { it.demands }.filter {
                it.epochDay >= visibleStart.toEpochDay() - 1.0 &&
                    it.epochDay <= visibleEnd.toEpochDay() + 1.0
            }
            assertEquals(expected, actual)
            assertTrue(actual.first().epochDay <= visibleStart.toEpochDay())
            assertTrue(actual.last().epochDay >= visibleEnd.toEpochDay())
        }
    }

    @Test fun contextValuesBeforeAndAfterDisplayContribute() {
        val all = entries(listOf(0.0, 4.0, 8.0))
        val center = start.plusDays(1)
        val result = binomialSmoothingForPeriod(all, 3, center, center) { it.demands }
        assertEquals(4.0, result.single { it.epochDay == center.toEpochDay().toDouble() }.mean, 1e-12)
        assertTrue(binomialSmoothing(listOf(all[1]), 3) { it.demands }.isEmpty())
    }

    @Test fun contextDoesNotInventValuesBeyondActualArchive() {
        val all = entries(List(12) { 5.0 })
        val result = binomialSmoothingForPeriod(all, 7, start, start.plusDays(11)) { it.demands }
        assertEquals(start.toEpochDay().toDouble(), result.first().epochDay, 0.0)
        assertEquals(start.toEpochDay() + 11.0, result.last().epochDay, 0.0)
    }

    @Test fun truncatedThreeDayEdgesRenormalizeMeanAndSpread() {
        val result = binomialSmoothing(entries(listOf(0.0, 4.0, 8.0)), 3, extendEdges = true) { it.demands }
        assertEquals(3, result.size)
        assertEquals(4.0 / 3.0, result.first().mean, 1e-12)
        assertEquals(20.0 / 3.0, result.last().mean, 1e-12)
        assertEquals(kotlin.math.sqrt(32.0 / 9.0), result.first().deviation, 1e-12)
        assertEquals(kotlin.math.sqrt(32.0 / 9.0), result.last().deviation, 1e-12)
    }

    @Test fun allWidthsReachBothEndpointsAndPreserveConstants() {
        for (width in listOf(3, 7, 10, 14)) {
            for (count in listOf(1, 2, 4, 20)) {
                val result = binomialSmoothing(entries(List(count) { 5.0 }), width, extendEdges = true) { it.demands }
                assertEquals(start.toEpochDay().toDouble(), result.first().epochDay, 0.0)
                assertEquals(start.toEpochDay() + count - 1.0, result.last().epochDay, 0.0)
                result.forEach {
                    assertEquals(5.0, it.mean, 1e-12)
                    assertEquals(0.0, it.deviation, 1e-12)
                }
            }
        }
    }

    @Test fun extendedEdgesStillRejectInteriorHoles() {
        val all = entries(List(20) { if (it == 9) null else 5.0 })
        val missingDate = all.filterIndexed { i, _ -> i != 9 }
        for (width in listOf(3, 7, 10, 14)) {
            val result = binomialSmoothing(all, width, extendEdges = true) { it.demands }
            assertEquals(result, binomialSmoothing(missingDate, width, extendEdges = true) { it.demands })
            assertFalse(result.any { kotlin.math.abs(it.epochDay - (start.toEpochDay() + 9.0)) < 1 })
        }
    }

    @Test fun boundariesAreMetricSpecificAndDoNotExtrapolate() {
        val all = entries(listOf(null, 2.0, 4.0, 8.0, null))
        val result = binomialSmoothingForPeriod(all, 3, start.minusDays(10), start.plusDays(20)) { it.demands }
        assertEquals(start.toEpochDay() + 1.0, result.first().epochDay, 0.0)
        assertEquals(start.toEpochDay() + 3.0, result.last().epochDay, 0.0)
    }

    @Test fun tenDayEndpointKernelIsSymmetricUnderTimeReversal() {
        val data = (0..19).map { (it % 7).toDouble() }
        val forward = binomialSmoothing(entries(data), 10, extendEdges = true) { it.demands }
        val reverse = binomialSmoothing(entries(data.reversed()), 10, extendEdges = true) { it.demands }.reversed()
        assertEquals(forward.size, reverse.size)
        forward.zip(reverse).forEach { (a, b) ->
            assertEquals(a.mean, b.mean, 1e-12)
            assertEquals(a.deviation, b.deviation, 1e-12)
        }
    }

    @Test fun fixedFourteenDayKernelHasCorrectMeanAndSpread() {
        assertEquals(14, CHART_SMOOTHING_DAYS)
        val point = smooth((0..13).map { it.toDouble() }, CHART_SMOOTHING_DAYS).single()
        assertEquals(start.toEpochDay() + 6.5, point.epochDay, 0.0)
        assertEquals(6.5, point.mean, 1e-12)
        assertEquals(kotlin.math.sqrt(13.0 / 4.0), point.deviation, 1e-12)
    }

    @Test fun fourteenDayImpulseUsesOrderThirteenWeights() {
        val values = List(14) { if (it == 6) 10.0 else 0.0 }
        assertEquals(10.0 * 1716.0 / 8192.0, smooth(values, 14).single().mean, 1e-12)
    }
}
