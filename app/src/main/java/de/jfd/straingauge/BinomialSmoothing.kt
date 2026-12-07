package de.jfd.straingauge

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.sqrt

/** Fixed smoothing width shared by all dashboard charts. */
const val CHART_SMOOTHING_DAYS = 14

/** Calendar position may be a half day for an even-sized window. */
data class SmoothedPoint(val epochDay: Double, val mean: Double, val deviation: Double)

/** Binomial mean and weighted population spread.
 * Strict windows remain available for numerical checks. With extendEdges enabled,
 * only support outside the first/last finite metric value is dropped and weights
 * are renormalized. Missing dates/values inside those bounds invalidate a window.
 */
fun binomialSmoothing(
    days: List<DayEntry>,
    width: Int,
    extendEdges: Boolean = false,
    valueOf: (DayEntry) -> Double?
): List<SmoothedPoint> {
    require(width == 3 || width == 7 || width == 10 || width == 14)
    val values = days.associate { day ->
        LocalDate.parse(day.date).toEpochDay() to valueOf(day)?.takeIf { it.isFinite() }
    }
    val validDates = values.filterValues { it != null }.keys
    val first = validDates.minOrNull() ?: return emptyList()
    val last = validDates.maxOrNull()!!
    val weights = DoubleArray(width)
    weights[0] = 1.0
    for (i in 1 until width) weights[i] = weights[i - 1] * (width - i) / i
    val half = (width - 1) / 2.0

    fun estimate(center: Double): SmoothedPoint? {
        // Half-day native grid for even windows. At exact archive endpoints,
        // distribute each tap over adjacent days to center the kernel on the date.
        val supportStart = center - half
        val left = floor(supportStart).toLong()
        val fraction = supportStart - left
        val taps = linkedMapOf<Long, Double>()
        for (i in weights.indices) {
            taps[left + i] = (taps[left + i] ?: 0.0) + weights[i] * (1.0 - fraction)
            if (fraction > 0.0) {
                taps[left + i + 1] = (taps[left + i + 1] ?: 0.0) + weights[i] * fraction
            }
        }
        val available = mutableListOf<Pair<Double, Double>>()
        for ((date, weight) in taps) {
            if (date < first || date > last) {
                if (extendEdges) continue else return null
            }
            val value = values[date] ?: return null
            available.add(weight to value)
        }
        val sum = available.sumOf { it.first }
        if (sum == 0.0) return null
        val mean = available.sumOf { (weight, value) -> weight * value } / sum
        val variance = available.sumOf { (weight, value) ->
            weight * (value - mean) * (value - mean)
        } / sum
        return SmoothedPoint(center, mean, sqrt(variance.coerceAtLeast(0.0)))
    }

    val centers = sortedSetOf<Double>()
    // Candidate dates suffice: a valid window must contain its central day(s).
    for (date in validDates) {
        val center = date + if (width % 2 == 0) 0.5 else 0.0
        if (center >= first && center <= last) centers.add(center)
    }
    if (extendEdges) {
        centers.add(first.toDouble())
        centers.add(last.toDouble())
    }
    return centers.mapNotNull { estimate(it) }
}

/** Full archive bounds are used before selecting visible centers; the period
 * filter must never introduce artificial edges or alter a boundary estimate.
 */
fun binomialSmoothingForPeriod(
    all: List<DayEntry>,
    width: Int,
    start: LocalDate,
    end: LocalDate,
    valueOf: (DayEntry) -> Double?
): List<SmoothedPoint> {
    val firstCenter = start.toEpochDay() - 1.0
    val lastCenter = end.toEpochDay() + 1.0
    return binomialSmoothing(all, width, extendEdges = true, valueOf = valueOf).filter {
        it.epochDay >= firstCenter && it.epochDay <= lastCenter
    }
}
