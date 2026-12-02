package com.example.hello.data.preferences

import com.example.hello.domain.model.RelationshipTerminology
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.DayOfWeek

class FakeUserPreferencesRepository(
    initialPreferences: UserPreferences = UserPreferences()
) : UserPreferencesRepository {

    private val _prefs = MutableStateFlow(initialPreferences)
    override val userPreferencesFlow: Flow<UserPreferences> = _prefs.asStateFlow()

    override suspend fun setUserName(name: String) {
        _prefs.update { it.copy(userName = name.trim()) }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        _prefs.update { it.copy(hasCompletedOnboarding = completed) }
    }

    override suspend fun setPreferredTerminology(terminology: RelationshipTerminology) {
        _prefs.update { it.copy(preferredTerminology = terminology) }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        _prefs.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setThemeStyle(themeStyle: ThemeStyle) {
        _prefs.update { it.copy(themeStyle = themeStyle) }
    }

    override suspend fun setFirstDayOfWeek(firstDayOfWeek: WeekStartDay) {
        _prefs.update { it.copy(firstDayOfWeek = firstDayOfWeek) }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        _prefs.update { it.copy(dynamicColor = enabled) }
    }

    override suspend fun setReduceAnimations(enabled: Boolean) {
        _prefs.update { it.copy(reduceAnimations = enabled) }
    }

    override suspend fun setNotificationTime(hour: Int, minute: Int) {
        _prefs.update { it.copy(notificationHour = hour, notificationMinute = minute) }
    }

    override suspend fun setCheckInDigestFrequency(frequency: CheckInDigestFrequency) {
        _prefs.update { it.copy(checkInDigestFrequency = frequency) }
    }

    override suspend fun setDefaultSnoozeDays(days: Int) {
        val safeDays = if (days in listOf(1, 3, 7)) days else 3
        _prefs.update { it.copy(defaultSnoozeDays = safeDays) }
    }

    override suspend fun setCheckInDigestWeekday(weekday: DayOfWeek) {
        _prefs.update { it.copy(checkInDigestWeekday = weekday) }
    }

    override suspend fun setSerendipityPromptsEnabled(enabled: Boolean) {
        _prefs.update { it.copy(serendipityPromptsEnabled = enabled) }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        _prefs.update { it.copy(hapticsEnabled = enabled) }
    }

    override suspend fun setHasSeededSampleData(seeded: Boolean) {
        _prefs.update { it.copy(hasSeededSampleData = seeded) }
    }

    override suspend fun setActiveFlowPresetId(presetId: String) {
        _prefs.update { it.copy(activeFlowPresetId = presetId) }
    }

    override suspend fun setWidgetImeHeightPx(isLandscape: Boolean, heightPx: Int) {
        val safeHeight = heightPx.coerceAtLeast(0)
        _prefs.update {
            if (isLandscape) {
                it.copy(widgetImeHeightLandscapePx = safeHeight)
            } else {
                it.copy(widgetImeHeightPortraitPx = safeHeight)
            }
        }
    }
}
