package com.example.hello.ui

import android.os.Build
import androidx.compose.ui.unit.dp
import com.example.hello.domain.model.FollowUp
import com.example.hello.domain.model.FollowUpKind
import com.example.hello.domain.model.HomeNavTab
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.ui.home.computeHomeHeaderScrollOffsetPx
import com.example.hello.ui.home.computeHomeTopScrimAlpha
import com.example.hello.ui.home.resolveAmbientHeaderWashHeightPx
import com.example.hello.ui.home.shouldUseSimplifiedAmbientWash
import com.example.hello.ui.home.components.resolveDockTabAccessibilityLabel
import com.example.hello.ui.home.components.shouldUseOffscreenFeatherLayer
import com.example.hello.ui.quickaction.components.resolveQuickCaptureHeaderTitle
import com.example.hello.ui.timeline.FutureTimelineNode
import com.example.hello.ui.timeline.formatBirthdayNodeDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DevicePerformanceAndUiAuditTest {

    // RAM-143: Home Ambient Header Wash & lazy scroll helpers
    @Test
    fun homeAmbientWashHelpers_boundHeightSimplifyUnderConstraintsAndTrackLazyScroll() {
        assertEquals(360f, resolveAmbientHeaderWashHeightPx(360f, 1000f), 0.01f)
        assertEquals(280f, resolveAmbientHeaderWashHeightPx(360f, 500f), 0.01f)
        assertEquals(0f, resolveAmbientHeaderWashHeightPx(360f, 0f), 0.01f)

        assertFalse(shouldUseSimplifiedAmbientWash(isReducedMotion = false, isLowRamDevice = false))
        assertTrue(shouldUseSimplifiedAmbientWash(isReducedMotion = true, isLowRamDevice = false))
        assertTrue(shouldUseSimplifiedAmbientWash(isReducedMotion = false, isLowRamDevice = true))

        assertEquals(0f, computeHomeHeaderScrollOffsetPx(0, 0, 360f), 0.01f)
        assertEquals(-120f, computeHomeHeaderScrollOffsetPx(0, 120, 360f), 0.01f)
        assertTrue(computeHomeHeaderScrollOffsetPx(1, 0, 360f) + 360f < 0f)

        assertEquals(0f, computeHomeTopScrimAlpha(0, 0, 64f), 0.01f)
        assertEquals(0.5f, computeHomeTopScrimAlpha(0, 32, 64f), 0.01f)
        assertEquals(1f, computeHomeTopScrimAlpha(1, 0, 64f), 0.01f)
    }

    // RAM-144: Deferred secondary tab warming on old/low-RAM/reduced-motion devices
    @Test
    fun shouldAutoWarmSecondaryTabs_disabledForReducedMotionLowRamOrPreAndroid12() {
        assertTrue(
            shouldAutoWarmSecondaryTabs(
                isReducedMotion = false,
                isLowRamDevice = false,
                sdkInt = Build.VERSION_CODES.S
            )
        )
        assertFalse(
            shouldAutoWarmSecondaryTabs(
                isReducedMotion = true,
                isLowRamDevice = false,
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            )
        )
        assertFalse(
            shouldAutoWarmSecondaryTabs(
                isReducedMotion = false,
                isLowRamDevice = true,
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            )
        )
        assertFalse(
            shouldAutoWarmSecondaryTabs(
                isReducedMotion = false,
                isLowRamDevice = false,
                sdkInt = Build.VERSION_CODES.R
            )
        )
    }

    // RAM-145: Single-source dock bottom inset floor for OEM gesture nav
    @Test
    fun resolveDockBottomInsetDp_appliesMinimumBreathingRoomWithoutDoublePadding() {
        assertEquals(10.dp, resolveDockBottomInsetDp(0.dp))
        assertEquals(10.dp, resolveDockBottomInsetDp(6.dp))
        assertEquals(24.dp, resolveDockBottomInsetDp(24.dp))
        assertEquals(48.dp, resolveDockBottomInsetDp(48.dp))
    }

    // RAM-146: Past Birthday Reminder copy never says "Upcoming birthday"
    @Test
    fun formatBirthdayNodeDescription_usesPastTenseForHistoricalBirthdays() {
        val pastWithoutAge = FutureTimelineNode.BirthdayNode(
            id = "past-bday-1",
            contactId = "c1",
            contactName = "QA Test Contact",
            avatarInitials = "QT",
            avatarBgIndex = 0,
            daysUntil = -1L,
            dateLabel = "Yesterday, Dec 2",
            turningAge = null,
            targetDate = LocalDate.of(2026, 12, 2)
        )
        val pastCopy = formatBirthdayNodeDescription(pastWithoutAge)
        assertFalse("Past birthday must never read as upcoming", pastCopy.contains("upcoming", ignoreCase = true))
        assertEquals("QA Test Contact's birthday", pastCopy)

        val pastWithAge = pastWithoutAge.copy(turningAge = 30)
        assertEquals("QA Test Contact turned 30", formatBirthdayNodeDescription(pastWithAge))

        val todayNode = pastWithoutAge.copy(daysUntil = 0L)
        assertTrue(formatBirthdayNodeDescription(todayNode).contains("Today is"))

        val futureNode = pastWithoutAge.copy(daysUntil = 5L)
        assertEquals("Upcoming birthday. Send a warm birthday note", formatBirthdayNodeDescription(futureNode))
    }

    // RAM-147: Quick Capture header respects RelationshipTerminology
    @Test
    fun resolveQuickCaptureHeaderTitle_respectsTerminologyAndOverrides() {
        assertEquals("Add Person", resolveQuickCaptureHeaderTitle(true, RelationshipTerminology.PEOPLE))
        assertEquals("Add Friend", resolveQuickCaptureHeaderTitle(true, RelationshipTerminology.FRIENDS))
        assertEquals("Add Connection", resolveQuickCaptureHeaderTitle(true, RelationshipTerminology.CONNECTIONS))
        assertEquals("Add Contact", resolveQuickCaptureHeaderTitle(true, RelationshipTerminology.CONTACTS))
        assertEquals("Add Memory", resolveQuickCaptureHeaderTitle(false, RelationshipTerminology.PEOPLE))
        assertEquals("Custom Title", resolveQuickCaptureHeaderTitle(true, RelationshipTerminology.PEOPLE, titleOverride = "Custom Title"))
    }

    // RAM-149: Dock offscreen compositing & tab accessibility labels
    @Test
    fun dockFeatherLayerAndTabLabels_avoidRestingOffscreenAndNameAllTabs() {
        assertFalse(shouldUseOffscreenFeatherLayer(0f))
        assertFalse(shouldUseOffscreenFeatherLayer(1f))
        assertTrue(shouldUseOffscreenFeatherLayer(0.5f))

        assertEquals("Home", resolveDockTabAccessibilityLabel(HomeNavTab.HOME, "Friends"))
        assertEquals("Friends", resolveDockTabAccessibilityLabel(HomeNavTab.PEOPLE, "Friends"))
        assertEquals("People", resolveDockTabAccessibilityLabel(HomeNavTab.PEOPLE, ""))
        assertEquals("Timeline", resolveDockTabAccessibilityLabel(HomeNavTab.TIMELINE, "Friends"))
    }

    // RAM-150: Profile Reminder Pill count matches Living Timeline horizon and multi-Contact FollowUps
    @Test
    fun countActiveProfileReminders_includesMultiContactAndRespectsBirthdayHorizonAndToggle() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 3)

        val primaryReminder = FollowUp(
            id = "fu-primary",
            contactId = "c1",
            participantIds = listOf("c1"),
            dueAt = FollowUp.computeDueAt(today.plusDays(2), hasExplicitTime = false, zoneId = zone),
            note = "Check in"
        )
        val secondaryMultiContactReminder = FollowUp(
            id = "fu-multi",
            contactId = "c2",
            participantIds = listOf("c2", "c1"),
            dueAt = FollowUp.computeDueAt(today.plusDays(4), hasExplicitTime = false, zoneId = zone),
            note = "Group lunch"
        )
        val doneReminder = FollowUp(
            id = "fu-done",
            contactId = "c1",
            participantIds = listOf("c1"),
            dueAt = FollowUp.computeDueAt(today.minusDays(1), hasExplicitTime = false, zoneId = zone),
            note = "Done item",
            doneAt = Instant.now()
        )
        val nearBirthday = FollowUp(
            id = "fu-bday-near",
            contactId = "c1",
            participantIds = listOf("c1"),
            dueAt = FollowUp.computeDueAt(today.plusDays(10), hasExplicitTime = false, zoneId = zone),
            note = "Birthday",
            kind = FollowUpKind.BIRTHDAY
        )
        val farBirthday = FollowUp(
            id = "fu-bday-far",
            contactId = "c1",
            participantIds = listOf("c1"),
            dueAt = FollowUp.computeDueAt(today.plusDays(120), hasExplicitTime = false, zoneId = zone),
            note = "Next year birthday",
            kind = FollowUpKind.BIRTHDAY
        )

        val all = listOf(primaryReminder, secondaryMultiContactReminder, doneReminder, nearBirthday, farBirthday)

        // Primary + multi-contact secondary + within-30d birthday = 3 (done and >30d birthday excluded)
        assertEquals(
            3,
            countActiveProfileReminders("c1", all, birthdayReminderEnabled = true, today = today, zoneId = zone)
        )
        // With birthday reminders disabled -> only primary + multi-contact = 2
        assertEquals(
            2,
            countActiveProfileReminders("c1", all, birthdayReminderEnabled = false, today = today, zoneId = zone)
        )
        // Null/blank contactId -> 0
        assertEquals(0, countActiveProfileReminders(null, all, today = today, zoneId = zone))
    }
}
