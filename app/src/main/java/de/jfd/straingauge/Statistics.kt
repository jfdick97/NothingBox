package de.jfd.straingauge

import java.time.LocalDate

private const val MIN_DAYS_PER_WEEK = 4
private const val MIN_CHANGE = 1.0
private const val EPSILON = 0.000000001

fun recordedVariance(values: List<Double>): Double? {
    if (values.size < 2) return null

    val mean = values.average()

    return values.sumOf { value ->
        val difference = value - mean
        difference * difference
    } / values.size
}

data class MetricTrend(
    val metricIndex: Int,
    val weeklyMeans: List<Double>
)

data class TrendAssessment(
    val start: LocalDate,
    val end: LocalDate,
    val assessedMetrics: Int,
    val warnings: List<MetricTrend>,
    val improvements: List<MetricTrend>
)

/** Compare days -13 through -7 with days -6 through today, inclusive. */
fun assessTrends(
    days: List<DayEntry>,
    today: LocalDate = LocalDate.now()
): TrendAssessment {
    val periodStarts = listOf(today.minusDays(13), today.minusDays(6))
    val daysByDate = days.associateBy { it.date }

    val warnings = mutableListOf<MetricTrend>()
    val improvements = mutableListOf<MetricTrend>()

    var assessedMetrics = 0

    metricNames.indices.forEach { metric ->
        val availableMeans = periodStarts.map { periodStart ->
            val values = (0L..6L).mapNotNull { offset ->
                daysByDate[periodStart.plusDays(offset).toString()]
                    ?.values()
                    ?.get(metric)
            }

            if (values.size >= MIN_DAYS_PER_WEEK) {
                values.average()
            } else {
                null
            }
        }

        if (availableMeans.any { it == null }) {
            return@forEach
        }

        val means = availableMeans.filterNotNull()
        assessedMetrics++

        // Anforderungen und Anspannung:
        // steigende Werte sind ungünstig.
        //
        // Energie und Handlungsspielraum:
        // fallende Werte sind ungünstig.
        val unfavorableDirection =
            if (metric < 2) 1.0 else -1.0

        val change = (means[1] - means[0]) * unfavorableDirection
        when {
            change >= MIN_CHANGE - EPSILON -> warnings += MetricTrend(metric, means)
            change <= -MIN_CHANGE + EPSILON -> improvements += MetricTrend(metric, means)
        }
    }

    return TrendAssessment(
        start = periodStarts.first(),
        end = today,
        assessedMetrics = assessedMetrics,
        warnings = warnings,
        improvements = improvements
    )
}

fun DayEntry.stressIndex(): Double? {
    val demandValue = demands ?: return null
    val tensionValue = tension ?: return null
    val energyValue = energy ?: return null
    val agencyValue = agency ?: return null

    return (
            demandValue +
                    tensionValue +
                    (10.0 - energyValue) +
                    (10.0 - agencyValue)
            ) / 4.0
}