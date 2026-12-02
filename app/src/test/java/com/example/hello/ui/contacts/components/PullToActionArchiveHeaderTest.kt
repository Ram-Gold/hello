package com.example.hello.ui.contacts.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PullToActionArchiveHeaderTest {

    @Test
    fun arrowFlipsFrom0To180AcrossPullProgress_andUpdatesLabelAtThreshold() {
        val start = computePullToActionArchiveVisualState(progress = 0f, isTriggered = false)
        assertEquals(0f, start.arrowRotationDeg, 0.001f)
        assertEquals("Pull for archive", start.label)

        val mid = computePullToActionArchiveVisualState(progress = 0.5f, isTriggered = false)
        assertEquals(90f, mid.arrowRotationDeg, 0.001f)
        assertEquals("Pull for archive", mid.label)

        val triggered = computePullToActionArchiveVisualState(progress = 1f, isTriggered = true)
        assertEquals(180f, triggered.arrowRotationDeg, 0.001f)
        assertEquals("Release for archive", triggered.label)

        val overPulled = computePullToActionArchiveVisualState(progress = 1.4f, isTriggered = true)
        assertEquals(180f, overPulled.arrowRotationDeg, 0.001f)
        assertEquals(1f, overPulled.alpha, 0.001f)
        assertEquals(1.15f, overPulled.scale, 0.001f)
    }

    @Test
    fun reducedMotion_disablesContinuousScaleAndSnapsArrowDirectionOnTrigger() {
        val pulling = computePullToActionArchiveVisualState(
            progress = 0.5f,
            isTriggered = false,
            isReducedMotion = true
        )
        assertEquals(1f, pulling.scale, 0.001f)
        assertEquals(0f, pulling.arrowRotationDeg, 0.001f)

        val triggered = computePullToActionArchiveVisualState(
            progress = 1f,
            isTriggered = true,
            isReducedMotion = true
        )
        assertEquals(1f, triggered.scale, 0.001f)
        assertEquals(180f, triggered.arrowRotationDeg, 0.001f)
    }
}
