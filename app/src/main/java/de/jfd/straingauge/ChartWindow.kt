package de.jfd.straingauge

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToLong

/** A calendar viewport, independent of metric completeness. 2/3 months = 60/90 days. */
data class ChartWindow(
    val start: LocalDate,
    val end: LocalDate,
    val maxOffsetDays: Float,
    val offsetDays: Float,
    val showWeeks: Boolean,
    val showPoints: Boolean
)

fun chartWindow(dates: List<LocalDate>, today: LocalDate, period: Int, offset: Float): ChartWindow {
    require(period in listOf(0, 28, 60, 90))
    val latest = maxOf(today, dates.maxOrNull() ?: today)
    val first = dates.minOrNull() ?: latest.minusDays(27)
    val maximum = if (period == 0) 0f else
        (ChronoUnit.DAYS.between(first, latest) - period + 1).coerceAtLeast(0L).toFloat()
    val bounded = offset.takeIf { it.isFinite() }?.coerceIn(0f, maximum) ?: 0f
    val end = latest.minusDays(bounded.roundToLong())
    val start = if (period == 0) first else end.minusDays(period.toLong() - 1)
    val visibleDays = ChronoUnit.DAYS.between(start, end) + 1
    return ChartWindow(start, end, maximum, bounded,
        showWeeks = period == 28 || period == 60 || (period == 0 && visibleDays <= 60),
        showPoints = visibleDays <= 60)
}

/** Calendar weeks begin on Monday. Renderer places each divider half a day earlier. */
fun weekStarts(start: LocalDate, end: LocalDate): List<LocalDate> = buildList {
    var monday = start.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
    while (monday <= end) {
        add(monday)
        monday = monday.plusWeeks(1)
    }
}

/** Shared across all five chart gestures. Callback returns consumed calendar days. */
data class ChartNavigation(
    val canScroll: Boolean,
    val showWeeks: Boolean,
    val showPoints: Boolean,
    val onPanDays: (Float) -> Float
)
