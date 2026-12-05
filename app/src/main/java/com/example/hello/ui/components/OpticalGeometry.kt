package com.example.hello.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sqrt

/**
 * Pure optical geometry and typographic alignment math for rounded pills, icon buttons,
 * Floating Bottom Dock capsules, and multi-line icon+text containers.
 *
 * Core formulas:
 * 1. **Band-integrated corner optical loss:**
 *    Integrating the rounded corner inset `r - sqrt(r^2 - t^2)` over the actual vertical
 *    band `[0, h/2]` occupied by centered text of height `h` inside a pill of height `2R`:
 *    - When `h = 2R` (full height): reduces exactly to `r * (1 - pi/4) * (r / R)`.
 *    - When `h/2 <= R - r` (content stays inside the flat vertical wall): returns `0.dp`.
 *    - When `h < 2R` on tall stadium pills (e.g. `20dp` text in a `60dp` pill): returns the
 *      exact equatorial curve inset (`~0.57dp`) without overcorrecting.
 * 2. **Concentric leading icon inset:**
 *    A leading icon sits concentric with a pill's semicircular endcap when its start inset
 *    matches its vertical clearance `(pillHeight - iconSize) / 2`.
 * 3. **First-line vertical icon alignment:**
 *    For multi-line rows using `Alignment.Top`, offsetting by `(firstLineHeight - iconSize) / 2`
 *    locks the icon center onto line 1 regardless of wrapping or system font scale.
 */
object OpticalGeometry {

    /** Exact geometric full-corner area-loss constant: `1 - pi / 4` (~0.21460184f). */
    const val CORNER_OPTICAL_LOSS_FACTOR: Float = (1.0 - PI / 4.0).toFloat()

    /**
     * Exact average horizontal optical space carved away by two rounded corners of [cornerRadius]
     * across a centered vertical content band of [contentHeight] inside a container of [pillHeight].
     *
     * Defaults to [contentHeight] = [pillHeight], which reduces to `r * (1 - pi/4) * (r / R)`.
     */
    fun cornerOpticalCompensation(
        cornerRadius: Dp,
        pillHeight: Dp,
        contentHeight: Dp = pillHeight
    ): Dp {
        if (pillHeight <= 0.dp || cornerRadius <= 0.dp || contentHeight <= 0.dp) return 0.dp
        val pillRadius = pillHeight.value / 2.0
        val r = cornerRadius.value.toDouble().coerceIn(0.0, pillRadius)
        val halfBand = (contentHeight.value / 2.0).coerceIn(0.0, pillRadius)
        val flatHalfHeight = pillRadius - r
        val tMax = (halfBand - flatHalfHeight).coerceIn(0.0, r)
        if (tMax <= 0.0) return 0.dp

        val underRoot = (r * r - tMax * tMax).coerceAtLeast(0.0)
        val missingArea = r * tMax - 0.5 * (tMax * sqrt(underRoot) + r * r * asin((tMax / r).coerceIn(0.0, 1.0)))
        return (missingArea / halfBand).toFloat().dp
    }

    /**
     * Computes concentric start padding for a leading icon and band-integrated end padding
     * for trailing text inside a wrap-content pill.
     */
    fun iconLabelPillPadding(
        verticalPadding: Dp,
        horizontalPadding: Dp,
        pillHeight: Dp,
        iconSize: Dp,
        cornerRadius: Dp = pillHeight / 2f,
        contentHeight: Dp = pillHeight
    ): PaddingValues {
        val pillRadius = (pillHeight.value / 2f).coerceAtLeast(0.001f)
        val pillFraction = (cornerRadius.value / pillRadius).coerceIn(0f, 1f)
        val targetConcentricStart = ((pillHeight - iconSize) / 2f).coerceAtLeast(verticalPadding)
        val minStart = minOf(verticalPadding, horizontalPadding)
        val maxStart = maxOf(verticalPadding, horizontalPadding)
        val blendedStart = (horizontalPadding + (targetConcentricStart - horizontalPadding) * pillFraction)
            .coerceIn(minStart, maxStart)
        val opticalEnd = horizontalPadding + cornerOpticalCompensation(
            cornerRadius = cornerRadius,
            pillHeight = pillHeight,
            contentHeight = contentHeight
        )
        return PaddingValues(
            start = blendedStart,
            top = verticalPadding,
            end = opticalEnd,
            bottom = verticalPadding
        )
    }

    /**
     * First-line vertical alignment offsets for a `Row(verticalAlignment = Alignment.Top)`
     * pairing a leading icon of [iconSize] with single- or multi-line text of [firstLineHeight].
     *
     * Returns `(iconTopPadding, textTopPadding)` so the icon center locks onto the vertical
     * center of line 1 without drifting downward when text wraps.
     */
    fun firstLineAlignmentOffsets(
        firstLineHeight: Dp,
        iconSize: Dp
    ): Pair<Dp, Dp> {
        val delta = (firstLineHeight - iconSize) / 2f
        return if (delta >= 0.dp) {
            delta to 0.dp
        } else {
            0.dp to (-delta)
        }
    }
}
