# Dashboard charts

All five charts use a fixed **14-calendar-day binomial mean**. The width is defined
once by `CHART_SMOOTHING_DAYS` in `BinomialSmoothing.kt`; there is no UI selector.
Previously saved width preferences are ignored. German/English chart explanations
state the fixed width.

Weights are row 13 of Pascal's triangle, normalized by their sum. The native
window center is a half day. At the first/last finite date of each metric, only
available taps are used and their weights renormalized. To produce an estimate
exactly at each integer endpoint, each half-aligned tap is split equally over
adjacent dates before truncation (a symmetric half-tap blend, up to 15 taps before
truncation). The ordinary 14-day kernel remains unchanged.

The band is ± one weighted population standard deviation, not a confidence
interval. A single available value has zero observed spread, not certainty.
Internal missing dates/values invalidate affected windows. Only actual outer
bounds allow smaller support. No values are invented beyond the archive and
viewport selection does not alter estimates. The band is clipped to the 0–10
plot range. Edge estimates can change when more data arrive.

Daily markers have 2 dp radius, the mean is a fine 1 dp dashed path (3 dp dash/gap),
the band has alpha 0.16, and raw daily connectors have alpha 0.35.

## Time windows and navigation

Both linked period selectors offer 30, 60 and 90 days plus the archive view.
The latter shows up to 365 calendar days, including days without a measurement.
For longer archives the label changes from All to 1 year and the view can pan.
Short archives keep their full span in All. Fixed windows retain their width.

Through 60 days each Monday has a divider and a diagonal date (28.12. or 12/28).
Longer windows mark the first of each month with an abbreviated month and a
two-digit year. They hide individual dots but retain line segments, mean and band.

Swiping any chart horizontally pans one shared calendar viewport with fling
support, clamped to archive bounds. Dragging right moves to older dates. All
metrics, stress statistics, period summaries, factor counts and visible dates
follow the viewport. The separate weekly-statistics card keeps its selected week.
Earlier/later buttons offer an alternative to gestures and Latest returns to the
latest window. Changing period resets the viewport to the latest dates; both
selectors remain linked. The arrows advance by one visible span, including in the yearly view.

Summary dates use the nearest whole day. Drawing adds the fractional remainder
to the coordinates of the raw line, points, mean, band, dividers and labels.
Extra samples outside the viewport keep segments continuous at the clip edges.

## Verification

JVM tests verify the 14-day kernel, mean/spread, short and constant archives,
renormalized edges, metric-specific bounds, internal gaps, viewport independence,
window lengths/bounds, 60/61-day thresholds and Monday boundaries across a year.
Historical 3/7/10-day numerical cases remain as regression checks of the general
filter; they are not user-selectable.

[The synthetic comparison](docs/smoothing-preview.png) approximates Compose sizes
and light/dark colors. It is not an Android screenshot. Regenerate with
`python tools/preview_smoothing.py` (NumPy/Matplotlib). Arial was unavailable during
review; DejaVu Sans was used. Smaller points obscure less of the mean; 90-day plots
remain dense overviews. Device visual and gesture checks are still needed.

Manual phone checks:

1. Verify that no smoothing-width chips remain, including after app restart with
   an older stored preference. All charts must use 14 days.
2. Check constant/fluctuating values, short archives and actual data edges;
   verify that internal gaps are not interpolated.
3. Swipe each chart including stress, fling to both bounds, and confirm that
   dates, summaries and factors move together while vertical scrolling works.
4. Check arrows, Latest, and both linked period selectors.
5. Check Monday and month labels at 60/61 days, in both languages and both themes.
6. Pan a multi-year archive from the latest date to the first, including across February 29.

## Responsive period labels

Both selectors consistently use 1 month / 2 months / 3 months / All (German:
1 Monat / 2 Monate / 3 Monate / Alles). The fourth option reads 1 year / 1 Jahr for longer archives. The windows are fixed 30/60/90 days.
Restored legacy 28-day selection state maps to 30 days, including navigation.

The selector measures actual label widths using the current locale, font and font
scale. If full labels cannot fit in one row, all month labels use
short forms together (Mon. / mo.). Full spoken labels remain available to screen
readers. On very narrow windows or large font settings, chips wrap to another
row instead of requiring horizontal scrolling to discover the last option.
Check both selectors in German/English, portrait/landscape, and large-font mode.

Label clipping fix: width estimation includes the chip's container and label
padding (32 dp total). Chip width is intrinsic rather than forcibly constrained
by an estimate; month labels have soft wrapping disabled so "Mon." cannot be
pushed into an invisible second line. FlowRow wraps whole chips where needed.
Verify "1 Mon. / 2 Mon. / 3 Mon." at narrow widths and enlarged font sizes.
