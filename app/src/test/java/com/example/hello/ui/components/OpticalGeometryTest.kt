package com.example.hello.ui.components

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class OpticalGeometryTest {

    @Test
    fun cornerOpticalLossFactor_matchesExactOneMinusPiOverFour() {
        val expected = (1.0 - PI / 4.0).toFloat()
        assertEquals(expected, OpticalGeometry.CORNER_OPTICAL_LOSS_FACTOR, 0.0001f)
        assertEquals(0.2146f, OpticalGeometry.CORNER_OPTICAL_LOSS_FACTOR, 0.0001f)
    }

    @Test
    fun cornerOpticalCompensation_fullHeightMatchesPiFormulaAndBandHeightAvoidsOvercorrection() {
        // Full-height stadium pill: height = 40dp (R = 20dp), r = 20dp -> 20 * 0.2146 = 4.292dp
        val fullPill = OpticalGeometry.cornerOpticalCompensation(cornerRadius = 20.dp, pillHeight = 40.dp)
        assertEquals(4.292f, fullPill.value, 0.01f)

        // Full-height partial corner: height = 28dp (R = 14dp), r = 8dp -> 8 * 0.2146 * (8/14) = 0.981dp
        val fullPartial = OpticalGeometry.cornerOpticalCompensation(cornerRadius = 8.dp, pillHeight = 28.dp)
        assertEquals(0.981f, fullPartial.value, 0.01f)

        // Band-integrated SpeedDialChip: 20dp text centered inside 60dp stadium pill (R = 30dp) -> 0.565dp (NOT 6.44dp!)
        val speedDialBand = OpticalGeometry.cornerOpticalCompensation(
            cornerRadius = 30.dp,
            pillHeight = 60.dp,
            contentHeight = 20.dp
        )
        assertEquals(0.565f, speedDialBand.value, 0.01f)

        // Content strictly inside flat vertical wall (R = 20dp, r = 12dp -> flat band = 16dp; content = 14dp) -> 0dp
        val flatWall = OpticalGeometry.cornerOpticalCompensation(
            cornerRadius = 12.dp,
            pillHeight = 40.dp,
            contentHeight = 14.dp
        )
        assertEquals(0f, flatWall.value, 0.0001f)

        // Sharp rectangle (r = 0dp) -> 0dp
        assertEquals(0f, OpticalGeometry.cornerOpticalCompensation(0.dp, 40.dp).value, 0.0001f)
    }

    @Test
    fun iconLabelPillPadding_producesConcentricStartAndBandIntegratedEnd() {
        // Full-height reference pill: py = 8dp, px = 16dp, height = 40dp (R = 20dp), icon = 24dp
        val reference = OpticalGeometry.iconLabelPillPadding(
            verticalPadding = 8.dp,
            horizontalPadding = 16.dp,
            pillHeight = 40.dp,
            iconSize = 24.dp
        )
        assertEquals(8f, reference.calculateStartPadding(LayoutDirection.Ltr).value, 0.01f)
        assertEquals(20.292f, reference.calculateEndPadding(LayoutDirection.Ltr).value, 0.01f)

        // SpeedDialChip: fixed 60dp height, 20dp text band, 22dp icon -> concentric start = 19dp, end = 20.565dp
        val speedDial = OpticalGeometry.iconLabelPillPadding(
            verticalPadding = 0.dp,
            horizontalPadding = 20.dp,
            pillHeight = 60.dp,
            iconSize = 22.dp,
            contentHeight = 20.dp
        )
        assertEquals(19f, speedDial.calculateStartPadding(LayoutDirection.Ltr).value, 0.01f)
        assertEquals(20.565f, speedDial.calculateEndPadding(LayoutDirection.Ltr).value, 0.01f)
    }

    @Test
    fun firstLineAlignmentOffsets_locksIconToFirstLineAcrossSizes() {
        val (icon16, text16) = OpticalGeometry.firstLineAlignmentOffsets(firstLineHeight = 24.dp, iconSize = 16.dp)
        assertEquals(4f, icon16.value, 0.001f)
        assertEquals(0f, text16.value, 0.001f)

        val (icon24, text24) = OpticalGeometry.firstLineAlignmentOffsets(firstLineHeight = 24.dp, iconSize = 24.dp)
        assertEquals(0f, icon24.value, 0.001f)
        assertEquals(0f, text24.value, 0.001f)

        // 22dp SAVED Hello mark next to 20dp text -> 0dp icon top, 1dp text top
        val (iconSaved, textSaved) = OpticalGeometry.firstLineAlignmentOffsets(firstLineHeight = 20.dp, iconSize = 22.dp)
        assertEquals(0f, iconSaved.value, 0.001f)
        assertEquals(1f, textSaved.value, 0.001f)
    }

    @Test
    fun squircleGeometry_producesStrictlyConvexAppleIosSquircleOnFab_andSubtleSquircleEndcapsOnCapsule() {
        // 60x60dp FAB with Apple iOS 22.5% corner ratio (r=13.5dp) and full continuous smoothing
        val fab = SquircleGeometry.computeCornerGeometry(
            width = 60f,
            height = 60f,
            cornerRadius = 13.5f,
            smoothing = 1.0f
        )
        org.junit.Assert.assertFalse("60x60 FAB must render continuous Apple squircle", fab.isPureCircular)
        assertEquals(13.5f * SquircleGeometry.APPLE_SHOULDER_RATIO, fab.shoulderDistanceX, 0.01f)
        assertEquals(fab.shoulderDistanceX, fab.shoulderDistanceY, 0.001f)
        org.junit.Assert.assertTrue("Shoulder (~20.64dp) must stay strictly within half-width (30dp)", fab.shoulderDistanceX < 30f)

        // Verify strict monotonic convex progression along top-right corner Bezier control points
        val sx = fab.scaleX
        val px = 60f - fab.shoulderDistanceX
        val c1x = 60f - SquircleGeometry.APPLE_C1_RATIO * sx
        val c2x = 60f - SquircleGeometry.APPLE_C2_RATIO * sx
        val p1x = 60f - SquircleGeometry.APPLE_P1_X_RATIO * sx
        val c3x = 60f - SquircleGeometry.APPLE_C3_X_RATIO * sx
        org.junit.Assert.assertTrue("Expected px < c1x < c2x < p1x < c3x", px < c1x && c1x < c2x && c2x < p1x && p1x < c3x)

        // Verify exact G1 collinearity across P1 (C2 -> P1 parallel to P1 -> C3)
        val inDx = SquircleGeometry.APPLE_P1_X_RATIO - SquircleGeometry.APPLE_C2_RATIO
        val inDy = SquircleGeometry.APPLE_P1_Y_RATIO - 0f
        val outDx = SquircleGeometry.APPLE_C3_X_RATIO - SquircleGeometry.APPLE_P1_X_RATIO
        val outDy = SquircleGeometry.APPLE_C3_Y_RATIO - SquircleGeometry.APPLE_P1_Y_RATIO
        val cross = inDx * outDy - inDy * outDx
        assertEquals("Tangents at P1 must be G1-collinear", 0f, cross, 0.0005f)

        // Zero smoothing -> pure circular corner
        val circular = SquircleGeometry.computeCornerGeometry(60f, 60f, 13.5f, smoothing = 0f)
        org.junit.Assert.assertTrue(circular.isPureCircular)
        assertEquals(13.5f, circular.effectiveRadius, 0.001f)

        // Elongated "+ Catching up?" capsule (172x60, r=30) preserves subtle squircle endcap curvature
        val capsule = SquircleGeometry.computeCornerGeometry(172f, 60f, 30f, smoothing = 1.0f)
        org.junit.Assert.assertFalse("Elongated Profile Encounter Pill must keep subtle squircle endcap", capsule.isPureCircular)
        assertEquals(30f, capsule.shoulderDistanceY, 0.01f)
        org.junit.Assert.assertTrue(
            "Horizontal endcap shoulder must extend slightly beyond 30dp (got ${capsule.shoulderDistanceX})",
            capsule.shoulderDistanceX > 30f && capsule.shoulderDistanceX <= 36f
        )

        // CachedG2SquircleShape returns identical cached Outline instance across unchanged frames
        val shape = CachedG2SquircleShape(
            cornerRadiusPxProvider = { 13.5f },
            smoothing = 0f
        )
        val density = androidx.compose.ui.unit.Density(1f)
        val fabSize = androidx.compose.ui.geometry.Size(60f, 60f)
        val firstOutline = shape.createOutline(fabSize, LayoutDirection.Ltr, density)
        val secondOutline = shape.createOutline(fabSize, LayoutDirection.Ltr, density)
        org.junit.Assert.assertSame("Identical quantized frames must reuse cached Outline", firstOutline, secondOutline)
        org.junit.Assert.assertTrue(
            "Zero-smoothing shape must produce Outline.Rounded",
            firstOutline is androidx.compose.ui.graphics.Outline.Rounded
        )
    }

    @Test
    fun dockTabOpticalPadding_meetsConcentricMinimumForAllTabs() {
        // 52dp-tall inner dock pill with 22dp icon and 20dp lineHeight -> concentric start = 15dp, optical end >= 15.6dp
        val padding = OpticalGeometry.iconLabelPillPadding(
            verticalPadding = 0.dp,
            horizontalPadding = 15.dp,
            pillHeight = 52.dp,
            iconSize = 22.dp,
            cornerRadius = 26.dp,
            contentHeight = 20.dp
        )
        val startDp = padding.calculateStartPadding(LayoutDirection.Ltr).value
        val endDp = padding.calculateEndPadding(LayoutDirection.Ltr).value
        assertEquals(15.0f, startDp, 0.01f)
        org.junit.Assert.assertTrue("Optical end must be >= 15.65dp, got $endDp", endDp >= 15.65f)

        // Verify every tab's optical pill width gives >= 15.65dp per side under symmetric centering
        val measuredContentWidths = listOf(
            "Home" to (70.9f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("People").homePillWidthDp),
            "People" to (76.5f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("People").relationshipPillWidthDp),
            "Friends" to (80.6f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("Friends").relationshipPillWidthDp),
            "Contacts" to (90.1f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("Contacts").relationshipPillWidthDp),
            "Connections" to (115.0f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("Connections").relationshipPillWidthDp),
            "Timeline" to (88.8f to com.example.hello.ui.home.components.DockMotionConfig.resolveThreeTabDockDimensions("People").timelinePillWidthDp)
        )
        measuredContentWidths.forEach { (label, pair) ->
            val (contentWidth, pillWidth) = pair
            val perSidePadding = (pillWidth - contentWidth) / 2f
            org.junit.Assert.assertTrue(
                "$label pill (${pillWidth}dp) must provide >= ${endDp}dp per side around ${contentWidth}dp content, got ${perSidePadding}dp",
                perSidePadding >= endDp
            )
        }
    }
}
