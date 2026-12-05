package com.example.hello.ui.home

import com.example.hello.ui.home.components.HomeGreetingFormatter
import com.example.hello.ui.home.components.StackedHomeGreeting
import com.example.hello.ui.theme.AmbientHeaderPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {

    @Test
    fun greetingPrefixForHour_mapsAll24HoursToTitleCaseBuckets() {
        for (hour in 0..4) {
            assertEquals("Hour $hour should be Good Evening", "Good Evening", HomeGreetingFormatter.greetingPrefixForHour(hour))
        }
        for (hour in 5..11) {
            assertEquals("Hour $hour should be Good Morning", "Good Morning", HomeGreetingFormatter.greetingPrefixForHour(hour))
        }
        for (hour in 12..16) {
            assertEquals("Hour $hour should be Good Afternoon", "Good Afternoon", HomeGreetingFormatter.greetingPrefixForHour(hour))
        }
        for (hour in 17..23) {
            assertEquals("Hour $hour should be Good Evening", "Good Evening", HomeGreetingFormatter.greetingPrefixForHour(hour))
        }
        // Out-of-range hour normalization
        assertEquals("Good Morning", HomeGreetingFormatter.greetingPrefixForHour(33))
        assertEquals("Good Evening", HomeGreetingFormatter.greetingPrefixForHour(-1))
    }

    @Test
    fun resolveStackedGreeting_formatsNamedAndBlankUsersCleanly() {
        assertEquals(
            StackedHomeGreeting(greetingLine = "Good Morning,", nameLine = "Ram"),
            HomeGreetingFormatter.resolveStackedGreeting(9, "  Ram  ")
        )
        assertEquals(
            StackedHomeGreeting(greetingLine = "Good Afternoon,", nameLine = "Christopher"),
            HomeGreetingFormatter.resolveStackedGreeting(14, "Christopher")
        )
        assertEquals(
            StackedHomeGreeting(greetingLine = "Good Evening", nameLine = null),
            HomeGreetingFormatter.resolveStackedGreeting(20, "   ")
        )
    }

    @Test
    fun formatInlineGreeting_dropsCommaWhenNameIsBlank() {
        assertEquals("Good Evening, Ram", HomeGreetingFormatter.formatInlineGreeting(18, "Ram"))
        assertEquals("Good Afternoon", HomeGreetingFormatter.formatInlineGreeting(13, ""))
        assertEquals("Good Morning", HomeGreetingFormatter.formatInlineGreeting(8, "  "))
    }

    @Test
    fun homeViewModel_onRefreshTimeOfDay_syncsGreetingHourAndAmbientHeaderPhase() {
        val viewModel = HomeViewModel()

        viewModel.onEvent(HomeUiEvent.OnRefreshTimeOfDay(hour = 9))
        assertEquals(9, viewModel.uiState.value.greetingHour)
        assertEquals(AmbientHeaderPhase.DAY, viewModel.uiState.value.ambientHeaderPhase)

        viewModel.onEvent(HomeUiEvent.OnRefreshTimeOfDay(hour = 18))
        assertEquals(18, viewModel.uiState.value.greetingHour)
        assertEquals(AmbientHeaderPhase.DUSK, viewModel.uiState.value.ambientHeaderPhase)

        viewModel.onEvent(HomeUiEvent.OnRefreshTimeOfDay(hour = 22))
        assertEquals(22, viewModel.uiState.value.greetingHour)
        assertEquals(AmbientHeaderPhase.NIGHT, viewModel.uiState.value.ambientHeaderPhase)
    }
}
