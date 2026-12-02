package com.example.hello.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.TOAST_DURATION_INFORMATIONAL_MS
import com.example.hello.ui.components.showHelloToast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.hello.data.preferences.ThemeMode

@Composable
fun SettingsAppearanceScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage ?: return@LaunchedEffect
        onEvent(SettingsUiEvent.OnDismissUserMessage)
        snackbarHostState.showHelloToast(
            message = msg,
            durationMs = TOAST_DURATION_INFORMATIONAL_MS
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            HelloToastHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + HelloToastDefaults.BOTTOM_MARGIN_DP)
            )
        },
        topBar = {
            PixelStyleTopBar(
                title = "Appearance & Feel",
                onNavigateBack = onNavigateBack,
                modifier = Modifier.padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SettingsSubsection(title = "Theme Mode") {
                    val entries = ThemeMode.entries
                    entries.forEachIndexed { index, mode ->
                        SelectableSettingItem(
                            title = mode.title,
                            subtitle = when (mode) {
                                ThemeMode.SYSTEM -> "Follow device dark mode settings"
                                ThemeMode.LIGHT -> "Always use light theme"
                                ThemeMode.DARK -> "Always use dark theme"
                            },
                            selected = uiState.themeMode == mode,
                            onClick = { onEvent(SettingsUiEvent.OnSelectThemeMode(mode)) },
                            shape = shapeFor(index, entries.size)
                        )
                    }
                }
            }

            item {
                SettingsSubsection(title = "Motion & Tactile Feel") {
                    SwitchSettingItem(
                        title = "Reduce Animations",
                        subtitle = "Turn off transitions and spring animations for instant 0ms cuts and reduced motion",
                        checked = uiState.reduceAnimations,
                        onCheckedChange = { onEvent(SettingsUiEvent.OnToggleReduceAnimations(it)) },
                        shape = shapeFor(0, 2)
                    )
                    SwitchSettingItem(
                        title = "Tactile Feedback",
                        subtitle = "Subtle haptic clicks for tabs, saves, and destructive actions",
                        checked = uiState.hapticsEnabled,
                        onCheckedChange = { onEvent(SettingsUiEvent.OnToggleHaptics(it)) },
                        shape = shapeFor(1, 2)
                    )
                }
            }
        }
    }
}
