package com.example.hello.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * Pure geometric parameters for Apple's iOS continuous squircle (`CALayerCornerCurve.continuous` /
 * `UIBezierPath` 3-cubic Bezier corner), eliminating circular `arcTo` segments and the G1->G0
 * curvature pinch on rounded squares such as the 60x60dp Quick-Add `+` FAB (r = 13.5dp, 22.5%
 * Apple iOS icon proportion) while preserving subtle continuous squircle curvature on elongated
 * capsule endcaps (e.g. the 172x60dp "+ Catching up?" Profile Encounter Pill) (ADR-0044).
 */
data class SquircleCornerGeometry(
    val effectiveRadius: Float,
    val effectiveSmoothing: Float,
    val shoulderDistanceX: Float,
    val shoulderDistanceY: Float,
    val scaleX: Float,
    val scaleY: Float
) {
    /** Backward-compatible symmetric shoulder accessor (horizontal shoulder). */
    val shoulderDistance: Float
        get() = shoulderDistanceX

    val isPureCircular: Boolean
        get() = effectiveSmoothing < 0.01f
}

object SquircleGeometry {

    const val DEFAULT_SMOOTHING: Float = 1.0f

    /**
     * Canonical Apple iOS continuous corner ratios normalized to corner radius `r`,
     * adjusted to enforce exact G1 collinearity at `P1`/`P2`, exact G2 zero-curvature
     * edge joins at `P0`/`P3` (`y''(0) = 0`), and strict convexity across all 3 cubics.
     */
    const val APPLE_SHOULDER_RATIO: Float = 1.528665f
    const val APPLE_C1_RATIO: Float = 1.088493f
    const val APPLE_C2_RATIO: Float = 0.868407f
    const val APPLE_P1_X_RATIO: Float = 0.631494f
    const val APPLE_P1_Y_RATIO: Float = 0.074911f
    const val APPLE_C3_X_RATIO: Float = 0.372824f
    const val APPLE_C3_Y_RATIO: Float = 0.156701f

    /** Subtle extra horizontal shoulder ratio on elongated stadium capsules (e.g. 172x60dp). */
    const val ELONGATED_CAPSULE_SHOULDER_BOOST: Float = 0.14f

    /**
     * Computes exact strictly-convex Apple iOS continuous squircle corner parameters for a rectangle
     * of [width] x [height] with requested [cornerRadius] and [smoothing] in `0f..1f`.
     */
    fun computeCornerGeometry(
        width: Float,
        height: Float,
        cornerRadius: Float,
        smoothing: Float = DEFAULT_SMOOTHING
    ): SquircleCornerGeometry {
        val halfW = (width / 2f).coerceAtLeast(0f)
        val halfH = (height / 2f).coerceAtLeast(0f)
        val maxRadius = minOf(halfW, halfH)
        val r = cornerRadius.coerceIn(0f, maxRadius)
        val s = smoothing.coerceIn(0f, 1f)

        if (maxRadius <= 0.01f || r <= 0.01f) {
            return SquircleCornerGeometry(
                effectiveRadius = 0f,
                effectiveSmoothing = 0f,
                shoulderDistanceX = 0f,
                shoulderDistanceY = 0f,
                scaleX = 0f,
                scaleY = 0f
            )
        }

        if (s < 0.01f) {
            return SquircleCornerGeometry(
                effectiveRadius = r,
                effectiveSmoothing = 0f,
                shoulderDistanceX = r,
                shoulderDistanceY = r,
                scaleX = r,
                scaleY = r
            )
        }

        // Interpolate shoulder multiplier from circular (1.0x) to Apple continuous (1.528665x)
        val shoulderMultiplier = 1f + (APPLE_SHOULDER_RATIO - 1f) * s
        val rawShoulder = r * shoulderMultiplier
        val maxCapX = minOf(halfW, halfH * (1f + ELONGATED_CAPSULE_SHOULDER_BOOST * s))
        val maxCapY = minOf(halfH, halfW * (1f + ELONGATED_CAPSULE_SHOULDER_BOOST * s))
        val shoulderX = minOf(rawShoulder, maxCapX)
        val shoulderY = minOf(rawShoulder, maxCapY)

        return SquircleCornerGeometry(
            effectiveRadius = r,
            effectiveSmoothing = s,
            shoulderDistanceX = shoulderX,
            shoulderDistanceY = shoulderY,
            scaleX = shoulderX / APPLE_SHOULDER_RATIO,
            scaleY = shoulderY / APPLE_SHOULDER_RATIO
        )
    }

    /**
     * Populates [targetPath] with a closed, strictly-convex Apple iOS continuous squircle outline
     * for `(0, 0, width, height)` using 3 symmetric cubic Bezier segments per corner (zero `arcTo`).
     */
    fun buildSquirclePath(
        width: Float,
        height: Float,
        cornerRadius: Float,
        smoothing: Float = DEFAULT_SMOOTHING,
        targetPath: Path = Path(),
        precomputedGeometry: SquircleCornerGeometry? = null
    ): Path {
        targetPath.reset()
        val g = precomputedGeometry ?: computeCornerGeometry(width, height, cornerRadius, smoothing)
        if (g.effectiveRadius <= 0.01f) {
            targetPath.addRect(Rect(0f, 0f, width, height))
            return targetPath
        }
        if (g.isPureCircular) {
            targetPath.addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = width,
                    bottom = height,
                    cornerRadius = CornerRadius(g.effectiveRadius, g.effectiveRadius)
                )
            )
            return targetPath
        }

        val sx = g.scaleX
        val sy = g.scaleY
        val px = g.shoulderDistanceX
        val py = g.shoulderDistanceY

        // Scaled Apple continuous corner offsets measured inward from each corner vertex
        val c1x = APPLE_C1_RATIO * sx
        val c2x = APPLE_C2_RATIO * sx
        val p1x = APPLE_P1_X_RATIO * sx
        val p1y = APPLE_P1_Y_RATIO * sy
        val c3x = APPLE_C3_X_RATIO * sx
        val c3y = APPLE_C3_Y_RATIO * sy
        val c4x = APPLE_C3_Y_RATIO * sx
        val c4y = APPLE_C3_X_RATIO * sy
        val p2x = APPLE_P1_Y_RATIO * sx
        val p2y = APPLE_P1_X_RATIO * sy
        val c5y = APPLE_C2_RATIO * sy
        val c6y = APPLE_C1_RATIO * sy

        // Start at top-left shoulder along top edge, trace clockwise
        targetPath.moveTo(px, 0f)

        // Top edge -> Top-Right corner (vertex at width, 0)
        targetPath.lineTo(width - px, 0f)
        targetPath.cubicTo(width - c1x, 0f, width - c2x, 0f, width - p1x, p1y)
        targetPath.cubicTo(width - c3x, c3y, width - c4x, c4y, width - p2x, p2y)
        targetPath.cubicTo(width, c5y, width, c6y, width, py)

        // Right edge -> Bottom-Right corner (vertex at width, height)
        targetPath.lineTo(width, height - py)
        targetPath.cubicTo(width, height - c6y, width, height - c5y, width - p2x, height - p2y)
        targetPath.cubicTo(width - c4x, height - c4y, width - c3x, height - c3y, width - p1x, height - p1y)
        targetPath.cubicTo(width - c2x, height, width - c1x, height, width - px, height)

        // Bottom edge -> Bottom-Left corner (vertex at 0, height)
        targetPath.lineTo(px, height)
        targetPath.cubicTo(c1x, height, c2x, height, p1x, height - p1y)
        targetPath.cubicTo(c3x, height - c3y, c4x, height - c4y, p2x, height - p2y)
        targetPath.cubicTo(0f, height - c5y, 0f, height - c6y, 0f, height - py)

        // Left edge -> Top-Left corner (vertex at 0, 0)
        targetPath.lineTo(0f, py)
        targetPath.cubicTo(0f, c6y, 0f, c5y, p2x, p2y)
        targetPath.cubicTo(c4x, c4y, c3x, c3y, p1x, p1y)
        targetPath.cubicTo(c2x, 0f, c1x, 0f, px, 0f)

        targetPath.close()
        return targetPath
    }
}

/**
 * Dynamic Apple iOS continuous squircle [Shape] with single-entry quantized outline caching so
 * morphing capsules (e.g. the 60x60dp Quick-Add `+` FAB -> Profile Encounter Pill) incur zero
 * redundant allocations when resting or across unchanged quantized frames (ADR-0044).
 */
class CachedG2SquircleShape(
    private val cornerRadiusPxProvider: Density.(Size) -> Float,
    private val smoothing: Float = SquircleGeometry.DEFAULT_SMOOTHING
) : Shape {
    private var cachedWidthQ: Int = -1
    private var cachedHeightQ: Int = -1
    private var cachedRadiusQ: Int = -1
    private var cachedOutline: Outline? = null
    private val reusablePath: Path = Path()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val rawRadius = with(density) { cornerRadiusPxProvider(size) }
            .coerceIn(0f, minOf(size.width, size.height) / 2f)
        val wQ = (size.width * 2f).roundToInt()
        val hQ = (size.height * 2f).roundToInt()
        val rQ = (rawRadius * 2f).roundToInt()

        val existing = cachedOutline
        if (existing != null && wQ == cachedWidthQ && hQ == cachedHeightQ && rQ == cachedRadiusQ) {
            return existing
        }

        val geom = SquircleGeometry.computeCornerGeometry(size.width, size.height, rawRadius, smoothing)
        val outline = if (geom.isPureCircular) {
            Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(geom.effectiveRadius, geom.effectiveRadius)
                )
            )
        } else {
            SquircleGeometry.buildSquirclePath(
                width = size.width,
                height = size.height,
                cornerRadius = rawRadius,
                smoothing = smoothing,
                targetPath = reusablePath,
                precomputedGeometry = geom
            )
            Outline.Generic(reusablePath)
        }

        cachedWidthQ = wQ
        cachedHeightQ = hQ
        cachedRadiusQ = rQ
        cachedOutline = outline
        return outline
    }
}
