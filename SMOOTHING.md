# Chart smoothing

The dashboard selector applies a persisted 3-, 7-, or 10-calendar-day binomial
window to demands, tension, energy, room to act, and the optional stress index.
The default is seven days. Daily points remain visible with faint connecting
lines; a fine dashed line (1 dp stroke, 3 dp dashes and gaps) shows the weighted mean and a translucent band shows
plus/minus one weighted population standard deviation (not a confidence interval).

Weights are row `width - 1` of Pascal's triangle, normalized by their sum.
For values 2, 8, 2, the three-day weights 1:2:1 give mean 5 and deviation 3.
A ten-day window is centered at a half-day position. The band is clipped to the
chart's fixed 0–10 range without changing its calculated values.

Windows use all available neighboring data, including dates before and
after the selected dashboard period. At the actual first/last finite value of
each metric, only available taps are used and their weights are renormalized. Daily points and summary statistics still
use only the selected period. Missing dates, missing metric values, or non-finite values INSIDE the metric's
first/last finite dates still invalidate affected windows; zeros are valid. Neither line nor band bridges invalid windows. The line and band are clipped to the selected period, with neighboring centers
retained to cover display boundaries. With contiguous support, the curve reaches the first and last finite metric date; it never extrapolates
beyond them. Edge estimates use less support and can change when new data arrive.
An explanatory message appears if no valid estimate is available. The stress
index uses only days with all four measurements, as before.

## Device checks

1. Change 3 → 7 → 10 days and check all four charts and the enabled stress chart.
2. Restart the app and verify that the selected width persists.
3. Check constant values (flat line, zero-width band) and fluctuating values.
4. Check missing days and missing individual metrics: no interpolation across gaps.
5. Change 4 weeks / 3 months / all and check the visible period boundaries.
6. Check German/English, light/dark themes, and a period without complete windows.

Pure JVM tests cover kernel values, spread, all widths, half-day positions, zeros,
missing/null/non-finite data, unordered input, and stress-index completeness.

## Endpoint convention and visual QA

Native ten-day windows remain centered at half days. To draw an estimate exactly
on each integer archive endpoint, each half-aligned binomial tap is distributed
equally over its adjacent days (the convolution with [1/2, 1/2]). Out-of-bounds
taps are then removed and the remaining weights normalized. This extra endpoint
kernel has up to eleven taps before truncation; ordinary ten-day windows are
unchanged. A single available value yields that value and zero observed spread,
not evidence of certainty.

Daily marker radius is 2 dp (previously 3 dp); dashed mean width remains 1 dp.
The deviation band retains alpha 0.16 and raw connectors alpha 0.35.

![Synthetic chart comparison](docs/smoothing-preview.png)

The preview compares old/new light plots and new dark plots for 28-day oscillation,
a 10-day-kernel rising series, an internal gap, and a dense 90-day series.
It approximates Compose sizes/colors; it is not an emulator screenshot. Its Python
calculation mirrors production math; JVM regression tests exercise Kotlin itself.
Regenerate with `python tools/preview_smoothing.py` (NumPy/Matplotlib required).
Arial was unavailable during review, so the preview uses DejaVu Sans.

Visual review: smaller markers obscure less of the dashed mean, and the band
remains subordinate in both themes. Ninety-day plots are still dense at phone
width; individual values cannot all be read precisely from this overview.
Internal gaps remain visible and no smoothing crosses them. On-device visual QA
is still needed, particularly display scaling and physical contrast.
