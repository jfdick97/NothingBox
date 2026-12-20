package de.jfd.straingauge

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

const val MAX_CHART_DAYS = 365

/** A calendar viewport, independent of metric completeness. 1/2/3 months = 30/60/90 days. */
data class ChartWindow(
    val start: LocalDate,
    val end: LocalDate,
    val maxOffsetDays: Float,
    val offsetDays: Float,
    val showWeeks: Boolean,
    val showPoints: Boolean
)

/** Map restored state from the former 4-week selection to the new 1-month view. */
fun normalizedChartPeriod(period: Int): Int = if (period == 28) 30 else period

fun chartWindow(dates: List<LocalDate>, today: LocalDate, period: Int, offset: Float): ChartWindow {
    val length = normalizedChartPeriod(period)
    require(length in listOf(0, 30, 60, 90))
    val latest = maxOf(today, dates.maxOrNull() ?: today)
    val first = dates.minOrNull() ?: latest.minusDays(29)
    val archiveDays = ChronoUnit.DAYS.between(first, latest) + 1
    val visibleDays = if (length == 0) minOf(archiveDays, MAX_CHART_DAYS.toLong()) else length.toLong()
    val maximum = (archiveDays - visibleDays).coerceAtLeast(0L).toFloat()
    val bounded = offset.takeIf { it.isFinite() }?.coerceIn(0f, maximum) ?: 0f
    val end = latest.minusDays(bounded.roundToLong())
    val start = end.minusDays(visibleDays - 1)
    return ChartWindow(start, end, maximum, bounded,
        showWeeks = visibleDays <= 60,
        showPoints = visibleDays <= 60)
}

/** Calendar weeks begin on Monday. */
fun weekStarts(start: LocalDate, end: LocalDate): List<LocalDate> = buildList {
    var monday = start.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
    while (monday <= end) {
        add(monday)
        monday = monday.plusWeeks(1)
    }
}

fun monthStarts(start: LocalDate, end: LocalDate): List<LocalDate> = buildList {
    var first = start.withDayOfMonth(1)
    if (first < start) first = first.plusMonths(1)
    while (first <= end) {
        add(first)
        first = first.plusMonths(1)
    }
}

fun axisLabel(date: LocalDate, weekly: Boolean, locale: Locale): String {
    if (weekly) {
        val pattern = if (locale.language == "de") "dd.MM." else "MM/dd"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
    val month = date.month.getDisplayName(TextStyle.SHORT, locale).take(3)
    return month + " " + date.format(DateTimeFormatter.ofPattern("yy", locale))
}

/** The fractional remainder keeps geometry continuous as the summary dates roll over. */
class ChartScale(start: LocalDate, end: LocalDate, shiftDays: Float, width: Float) {
    private val origin = start.toEpochDay().toDouble() - shiftDays
    private val pixelsPerDay = width.toDouble() / (end.toEpochDay() - start.toEpochDay()).coerceAtLeast(1L)
    fun x(day: Double): Float = ((day - origin) * pixelsPerDay).toFloat()
}

/** Shared across all five chart gestures. Callback returns consumed calendar days. */
data class ChartNavigation(
    val canScroll: Boolean,
    val showWeeks: Boolean,
    val showPoints: Boolean,
    val shiftDays: () -> Float,
    val onPanDays: (Float) -> Float
)
