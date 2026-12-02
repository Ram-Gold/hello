package com.example.hello.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import com.example.hello.domain.model.TagColorPalette
import com.example.hello.ui.components.TagColorCache
import com.example.hello.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.TOAST_DURATION_INFORMATIONAL_MS
import com.example.hello.ui.components.showHelloToast
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.ui.components.ClearTextTrailingIcon
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.components.HelloIcons

private fun settingsBadgeColors(paletteName: String, isDark: Boolean): Pair<Color, Color> {
    val spec = TagColorPalette.PALETTE.firstOrNull { it.name == paletteName }
        ?: TagColorPalette.PALETTE.first()
    val tone = if (isDark) spec.dark else spec.light
    return TagColorCache.parseColor(tone.containerHex) to TagColorCache.parseColor(tone.contentHex)
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToFlows: () -> Unit = {},
    onNavigateToTags: () -> Unit = {},
    onNavigateToData: () -> Unit = {},
    onNavigateToAppearance: () -> Unit = {},
    onNavigateToPreferences: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalIsDarkTheme.current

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
                title = "Settings",
                onNavigateBack = onNavigateBack,
                modifier = Modifier.padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    SettingsSubsection(title = "Personal") {
                        val profileColors = remember(isDark) { settingsBadgeColors("Peach", isDark) }
                        ExpressiveNavigationItem(
                            title = "Your Name",
                            subtitle = "${uiState.userName}, tap to edit greeting name",
                            icon = HelloIcons.User,
                            colors = profileColors,
                            onClick = { onEvent(SettingsUiEvent.OnOpenEditNameDialog) },
                            shape = shapeFor(0, 3)
                        )

                        val tagColors = remember(isDark) { settingsBadgeColors("Sage", isDark) }
                        ExpressiveNavigationItem(
                            title = "Directory & Tags",
                            subtitle = "${uiState.terminology.pluralTitle}, ${uiState.tags.size} active tags",
                            icon = HelloIcons.Tag,
                            colors = tagColors,
                            onClick = onNavigateToTags,
                            shape = shapeFor(1, 3),
                            trailingBadge = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "${uiState.tags.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        )

                        val flowColors = remember(isDark) { settingsBadgeColors("Amber", isDark) }
                        val activePresetName = uiState.flowPresets.firstOrNull { it.id == uiState.activeFlowPresetId }?.name ?: "Default"
                        ExpressiveNavigationItem(
                            title = "Capture Flow",
                            subtitle = "$activePresetName, Quick Add buttons",
                            icon = HelloIcons.Zap,
                            colors = flowColors,
                            onClick = onNavigateToFlows,
                            shape = shapeFor(2, 3)
                        )
                    }
                }

                item {
                    SettingsSubsection(title = "Schedule & Feel") {
                        val prefColors = remember(isDark) { settingsBadgeColors("Rose", isDark) }
                        val formattedTime = formatReminderTime(
                            context,
                            uiState.notificationHour,
                            uiState.notificationMinute
                        )
                        ExpressiveNavigationItem(
                            title = "Notifications & Schedule",
                            subtitle = "Reminders at $formattedTime, ${uiState.defaultSnoozeDays}d snooze",
                            icon = HelloIcons.Bell,
                            colors = prefColors,
                            onClick = onNavigateToPreferences,
                            shape = shapeFor(0, 2)
                        )

                        val appColors = remember(isDark) { settingsBadgeColors("Lavender", isDark) }
                        val motionSubtitle = if (uiState.reduceAnimations) "Reduced motion" else "Standard motion"
                        val hapticsSubtitle = if (uiState.hapticsEnabled) "Haptics on" else "Haptics muted"
                        ExpressiveNavigationItem(
                            title = "Appearance & Feel",
                            subtitle = "${uiState.themeMode.title}, $motionSubtitle, $hapticsSubtitle",
                            icon = HelloIcons.Droplet,
                            colors = appColors,
                            onClick = onNavigateToAppearance,
                            shape = shapeFor(1, 2)
                        )
                    }
                }

                item {
                    SettingsSubsection(title = "Data & About") {
                        val dataColors = remember(isDark) { settingsBadgeColors("Sky", isDark) }
                        ExpressiveNavigationItem(
                            title = "Data & Portability",
                            subtitle = "${uiState.databaseStats.contactsCount} ${uiState.terminology.pluralTitle.lowercase()}, export bundles & backups",
                            icon = HelloIcons.Database,
                            colors = dataColors,
                            onClick = onNavigateToData,
                            shape = shapeFor(0, 2)
                        )

                        val aboutColors = remember(isDark) { settingsBadgeColors("Soft Gray", isDark) }
                        ExpressiveNavigationItem(
                            title = "About Hello",
                            subtitle = "On-device only, private by design",
                            icon = HelloIcons.Info,
                            colors = aboutColors,
                            onClick = onNavigateToAbout,
                            shape = shapeFor(1, 2)
                        )
                    }
                }
            }
        }

        if (uiState.isEditingName) {
            var inputName by remember(uiState.userName) { mutableStateOf(uiState.userName) }
            val isSaveEnabled = inputName.trim().isNotEmpty()

            com.example.hello.ui.components.HelloAlertDialog(
                onDismissRequest = { onEvent(SettingsUiEvent.OnDismissEditNameDialog) },
                title = "Edit Your Name",
                text = {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Name") },
                        trailingIcon = {
                            ClearTextTrailingIcon(
                                value = inputName,
                                onClear = { inputName = "" },
                                contentDescription = "Clear name"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { onEvent(SettingsUiEvent.OnSaveUserName(inputName.trim())) },
                        enabled = isSaveEnabled,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onEvent(SettingsUiEvent.OnDismissEditNameDialog) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Preview(name = "Settings Hub Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsScreenLightPreview() {
    HelloTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState(terminology = RelationshipTerminology.PEOPLE),
            onEvent = {},
            onNavigateBack = {}
        )
    }
}

@Preview(name = "Settings Hub Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 844)
@Composable
fun SettingsScreenDarkPreview() {
    HelloTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState(terminology = RelationshipTerminology.FRIENDS),
            onEvent = {},
            onNavigateBack = {}
        )
    }
}
