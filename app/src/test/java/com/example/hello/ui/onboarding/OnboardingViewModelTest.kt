package com.example.hello.ui.onboarding

import com.example.hello.data.preferences.FakeUserPreferencesRepository
import com.example.hello.data.preferences.ThemeMode
import com.example.hello.data.preferences.UserPreferences
import com.example.hello.data.preferences.WeekStartDay
import com.example.hello.domain.model.RelationshipTerminology
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakePreferencesRepository: FakeUserPreferencesRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakePreferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(hasCompletedOnboarding = false)
        )
        viewModel = OnboardingViewModel(fakePreferencesRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_startsAtStep0With6StepsAndNotCompleted() {
        val state = viewModel.uiState.value
        assertEquals(0, state.currentStep)
        assertEquals(6, state.totalSteps)
        assertEquals(RelationshipTerminology.PEOPLE, state.selectedTerminology)
        assertEquals(ThemeMode.SYSTEM, state.selectedThemeMode)
        assertEquals(WeekStartDay.MONDAY, state.selectedFirstDayOfWeek)
        assertFalse(state.isReplay)
        assertFalse(state.isCompleted)
    }

    @Test
    fun stepNavigation_advancesAndRetreatsWithin6StepBounds() {
        repeat(5) { expectedStep ->
            assertEquals(expectedStep, viewModel.uiState.value.currentStep)
            viewModel.onEvent(OnboardingUiEvent.OnNextStep)
        }
        assertEquals(5, viewModel.uiState.value.currentStep)
        assertTrue(viewModel.uiState.value.isLastStep)

        // Cannot advance past last step (5)
        viewModel.onEvent(OnboardingUiEvent.OnNextStep)
        assertEquals(5, viewModel.uiState.value.currentStep)

        // Retreat back to 0
        for (expectedStep in 4 downTo 0) {
            viewModel.onEvent(OnboardingUiEvent.OnPreviousStep)
            assertEquals(expectedStep, viewModel.uiState.value.currentStep)
        }

        // Cannot retreat past 0
        viewModel.onEvent(OnboardingUiEvent.OnPreviousStep)
        assertEquals(0, viewModel.uiState.value.currentStep)
    }

    @Test
    fun onSelectThemeMode_updatesStateAndPersistsImmediately() = runTest {
        viewModel.onEvent(OnboardingUiEvent.OnSelectThemeMode(ThemeMode.DARK))
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.uiState.value.selectedThemeMode)
        assertEquals(ThemeMode.DARK, fakePreferencesRepository.userPreferencesFlow.first().themeMode)
    }

    @Test
    fun onSelectFirstDayOfWeek_updatesStateAndPersistsImmediately() = runTest {
        viewModel.onEvent(OnboardingUiEvent.OnSelectFirstDayOfWeek(WeekStartDay.SUNDAY))
        advanceUntilIdle()

        assertEquals(WeekStartDay.SUNDAY, viewModel.uiState.value.selectedFirstDayOfWeek)
        assertEquals(WeekStartDay.SUNDAY, fakePreferencesRepository.userPreferencesFlow.first().firstDayOfWeek)
    }

    @Test
    fun onSelectTerminology_updatesStateAndPersistsImmediately() = runTest {
        viewModel.onEvent(OnboardingUiEvent.OnSelectTerminology(RelationshipTerminology.FRIENDS))
        advanceUntilIdle()

        assertEquals(RelationshipTerminology.FRIENDS, viewModel.uiState.value.selectedTerminology)
        assertEquals(
            RelationshipTerminology.FRIENDS,
            fakePreferencesRepository.userPreferencesFlow.first().preferredTerminology
        )
    }

    @Test
    fun onFinishOnboarding_savesUserNameAndAllPreferencesAndMarksCompleted() = runTest {
        var callbackCalled = false

        viewModel.onEvent(OnboardingUiEvent.OnUserNameChange("  Ram  "))
        viewModel.onEvent(OnboardingUiEvent.OnSelectThemeMode(ThemeMode.DARK))
        viewModel.onEvent(OnboardingUiEvent.OnSelectFirstDayOfWeek(WeekStartDay.SUNDAY))
        viewModel.onEvent(OnboardingUiEvent.OnSelectTerminology(RelationshipTerminology.CONNECTIONS))

        viewModel.onEvent(OnboardingUiEvent.OnFinishOnboarding {
            callbackCalled = true
        })
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCompleted)
        assertTrue(callbackCalled)

        val savedPrefs = fakePreferencesRepository.userPreferencesFlow.first()
        assertEquals("Ram", savedPrefs.userName)
        assertEquals(ThemeMode.DARK, savedPrefs.themeMode)
        assertEquals(WeekStartDay.SUNDAY, savedPrefs.firstDayOfWeek)
        assertEquals(RelationshipTerminology.CONNECTIONS, savedPrefs.preferredTerminology)
        assertTrue(savedPrefs.hasCompletedOnboarding)
    }

    @Test
    fun onFinishOnboarding_withBlankName_doesNotOverwriteExistingUserName() = runTest {
        val customPrefs = FakeUserPreferencesRepository(
            UserPreferences(
                userName = "Sam",
                hasCompletedOnboarding = false
            )
        )
        val customVm = OnboardingViewModel(customPrefs)
        advanceUntilIdle()

        customVm.onEvent(OnboardingUiEvent.OnUserNameChange("   "))
        customVm.onEvent(OnboardingUiEvent.OnFinishOnboarding {})
        advanceUntilIdle()

        val savedPrefs = customPrefs.userPreferencesFlow.first()
        assertEquals("Sam", savedPrefs.userName)
        assertTrue(savedPrefs.hasCompletedOnboarding)
    }

    @Test
    fun replayMode_prefillsExistingPreferencesAndFinishPreservesThem() = runTest {
        val existingPrefsRepo = FakeUserPreferencesRepository(
            UserPreferences(
                userName = "Jordan",
                hasCompletedOnboarding = true,
                preferredTerminology = RelationshipTerminology.CONTACTS,
                themeMode = ThemeMode.LIGHT,
                firstDayOfWeek = WeekStartDay.SUNDAY
            )
        )
        val replayVm = OnboardingViewModel(
            preferencesRepository = existingPrefsRepo,
            isReplay = true
        )
        advanceUntilIdle()

        val state = replayVm.uiState.value
        assertTrue(state.isReplay)
        assertEquals("Jordan", state.userNameInput)
        assertEquals(ThemeMode.LIGHT, state.selectedThemeMode)
        assertEquals(WeekStartDay.SUNDAY, state.selectedFirstDayOfWeek)
        assertEquals(RelationshipTerminology.CONTACTS, state.selectedTerminology)

        var finished = false
        replayVm.onEvent(OnboardingUiEvent.OnFinishOnboarding {
            finished = true
        })
        advanceUntilIdle()

        assertTrue(finished)
        val savedPrefs = existingPrefsRepo.userPreferencesFlow.first()
        assertEquals("Jordan", savedPrefs.userName)
        assertTrue(savedPrefs.hasCompletedOnboarding)
        assertEquals(ThemeMode.LIGHT, savedPrefs.themeMode)
        assertEquals(WeekStartDay.SUNDAY, savedPrefs.firstDayOfWeek)
        assertEquals(RelationshipTerminology.CONTACTS, savedPrefs.preferredTerminology)
    }

    @Test
    fun twoLayerTerminology_exposesPrimaryDirectoryOptionsAndCoreSphereTags() {
        assertEquals(
            listOf(RelationshipTerminology.PEOPLE, RelationshipTerminology.CONTACTS),
            RelationshipTerminology.primaryDirectoryOptions
        )
        assertEquals(
            listOf("friends", "work", "family", "uni"),
            RelationshipTerminology.coreSphereTags
        )
        assertEquals(
            "No people tagged \"friends\" yet.",
            RelationshipTerminology.PEOPLE.emptyTagFilterMessage("#friends")
        )
    }
}
