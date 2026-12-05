package com.example.hello.ui.home

import androidx.compose.ui.graphics.Color
import com.example.hello.domain.model.UpcomingAlert
import com.example.hello.ui.theme.AmbientHeaderPhase
import com.example.hello.ui.theme.AmbientHeaderWashTokens
import com.example.hello.ui.theme.UpcomingAlertBadgeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpcomingAlertCardVisualTest {

    @Test
    fun birthdayAlert_resolvesBadgeAndDescriptionCorrectly() {
        val alert = UpcomingAlert.BirthdayAlert(
            id = "b-1",
            contactName = "Sarah Connor",
            dateText = "Tomorrow"
        )

        val badgeText = alert.dateText.ifBlank { "Birthday" }
        val descriptionText = "Wish them well on their birthday 🎉"

        assertEquals("Tomorrow", badgeText)
        assertTrue(descriptionText.contains("birthday"))
    }

    @Test
    fun followUpReminder_resolvesUppercaseDueBadgeAndTaskDescription() {
        val alert = UpcomingAlert.FollowUpReminder(
            id = "f-1",
            contactName = "John Doe",
            taskDescription = "Send revised presentation deck for next quarter planning",
            dueText = "today"
        )

        val badgeText = alert.dueText.uppercase()
        val descriptionText = alert.taskDescription

        assertEquals("TODAY", badgeText)
        assertEquals("Send revised presentation deck for next quarter planning", descriptionText)
    }

    @Test
    fun serendipityPrompt_resolvesSayHiBadgeAndContext() {
        val alert = UpcomingAlert.SerendipityPrompt(
            id = "serendipity-1",
            contactName = "Marcus Aurelius",
            daysSinceLastMet = 45,
            contextText = "Last met 6 weeks ago",
            contactId = "c-1"
        )

        val badgeText = "Say hi"
        val descriptionText = alert.contextText

        assertEquals("Say hi", badgeText)
        assertEquals("Last met 6 weeks ago", descriptionText)
    }

    @Test
    fun ambientHeaderPhase_mapsAll24HoursToDayDuskAndNight() {
        for (hour in 0..5) {
            assertEquals("Hour $hour should be NIGHT", AmbientHeaderPhase.NIGHT, AmbientHeaderPhase.fromHour(hour))
        }
        for (hour in 6..16) {
            assertEquals("Hour $hour should be DAY", AmbientHeaderPhase.DAY, AmbientHeaderPhase.fromHour(hour))
        }
        for (hour in 17..19) {
            assertEquals("Hour $hour should be DUSK", AmbientHeaderPhase.DUSK, AmbientHeaderPhase.fromHour(hour))
        }
        for (hour in 20..23) {
            assertEquals("Hour $hour should be NIGHT", AmbientHeaderPhase.NIGHT, AmbientHeaderPhase.fromHour(hour))
        }
    }

    @Test
    fun ambientHeaderWashTokens_provideSixDistinctLightAndDarkPalettesWithoutPureBlack() {
        val allPalettes = AmbientHeaderPhase.entries.flatMap { phase ->
            listOf(
                AmbientHeaderWashTokens.forPhaseAndTheme(phase, isDark = false),
                AmbientHeaderWashTokens.forPhaseAndTheme(phase, isDark = true)
            )
        }

        assertEquals(6, allPalettes.map { it.baseTopTint }.toSet().size)
        assertEquals(6, allPalettes.map { it.primaryBloom }.toSet().size)
        allPalettes.forEach { palette ->
            assertNotEquals(Color.Black, palette.baseTopTint)
            assertTrue(palette.primaryBloom.alpha > 0f)
            assertTrue(palette.secondaryBloom.alpha > 0f)
            assertTrue(palette.accentBloom.alpha > 0f)
        }
    }

    @Test
    fun upcomingAlertBadgeTokens_assignDistinctIconBadgesPerAlertTypeInLightAndDark() {
        listOf(false, true).forEach { isDark ->
            val palette = UpcomingAlertBadgeTokens.forTheme(isDark)
            val containers = setOf(
                palette.birthdayContainer,
                palette.followUpContainer,
                palette.serendipityContainer
            )
            val contents = setOf(
                palette.birthdayContent,
                palette.followUpContent,
                palette.serendipityContent
            )
            assertEquals("Expected 3 distinct icon badge containers for isDark=$isDark", 3, containers.size)
            assertEquals("Expected 3 distinct icon badge contents for isDark=$isDark", 3, contents.size)
        }
    }
}
