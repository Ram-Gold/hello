package com.example.hello.ui.settings

import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.hello.data.preferences.CheckInDigestFrequency
import com.example.hello.data.preferences.WeekStartDay
import com.example.hello.platform.notification.CheckInDigestWorker
import com.example.hello.platform.notification.FollowUpAlarmScheduler
import com.example.hello.platform.notification.FollowUpNotificationHelper
import com.example.hello.ui.components.HelloAlertDialog
import com.example.hello.ui.components.HelloIcons
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.NotificationExplainerDialog
import com.example.hello.ui.components.TOAST_DURATION_INFORMATIONAL_MS
import com.example.hello.ui.components.showHelloToast
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsPreferencesScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val alarmScheduler = remember(context) { FollowUpAlarmScheduler(context) }
    var notificationsDeliverable by remember { mutableStateOf(FollowUpNotificationHelper.isFullyDeliverable(context)) }
    var digestDeliverable by remember {
        mutableStateOf(
            FollowUpNotificationHelper.isFullyDeliverable(context, CheckInDigestWorker.CHANNEL_ID)
        )
    }
    var exactAlarmsGranted by remember { mutableStateOf(alarmScheduler.canScheduleExactAlarms()) }
    var showNotificationExplainer by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var hasRequestedRuntimePermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        hasRequestedRuntimePermission = true
        notificationsDeliverable = FollowUpNotificationHelper.isFullyDeliverable(context)
        digestDeliverable = FollowUpNotificationHelper.isFullyDeliverable(context, CheckInDigestWorker.CHANNEL_ID)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsDeliverable = FollowUpNotificationHelper.isFullyDeliverable(context)
                digestDeliverable = FollowUpNotificationHelper.isFullyDeliverable(context, CheckInDigestWorker.CHANNEL_ID)
                exactAlarmsGranted = alarmScheduler.canScheduleExactAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage ?: return@LaunchedEffect
        onEvent(SettingsUiEvent.OnDismissUserMessage)
        snackbarHostState.showHelloToast(
            message = msg,
            durationMs = TOAST_DURATION_INFORMATIONAL_MS
        )
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val formattedReminderTime = remember(uiState.notificationHour, uiState.notificationMinute, is24Hour) {
        formatReminderTime(context, uiState.notificationHour, uiState.notificationMinute)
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
                title = "Notifications & Schedule",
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
                SettingsSubsection(title = "Reminder Delivery Time") {
                    SettingsItem(
                        title = "Default Reminder Time",
                        subtitle = "Used for date-only reminders and Check-in Digest",
                        shape = shapeFor(0, 1),
                        leadingIcon = {
                            Icon(HelloIcons.Clock, null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingContent = {
                            Text(
                                text = formattedReminderTime,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = { showTimePickerDialog = true }
                    )
                }
            }

            item {
                val snoozeOptions = listOf(
                    1 to Pair("1 day", "Quick nudge tomorrow"),
                    3 to Pair("3 days", "Gentle space before checking back (default)"),
                    7 to Pair("1 week", "Low-pressure weekly snooze")
                )
                SettingsSubsection(title = "Default Snooze") {
                    snoozeOptions.forEachIndexed { index, (days, copy) ->
                        SelectableSettingItem(
                            title = copy.first,
                            subtitle = copy.second,
                            selected = uiState.defaultSnoozeDays == days,
                            onClick = { onEvent(SettingsUiEvent.OnSelectDefaultSnoozeDays(days)) },
                            shape = shapeFor(index, snoozeOptions.size)
                        )
                    }
                }
            }

            item {
                val showExactAlarmRow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val itemCount = if (showExactAlarmRow) 3 else 2
                SettingsSubsection(title = "Notification Access") {
                    SettingsItem(
                        title = "Reminder Alerts",
                        subtitle = if (notificationsDeliverable) {
                            "Enabled for scheduled on-device reminders"
                        } else {
                            "Turned off in Android settings. Tap to enable alerts."
                        },
                        shape = shapeFor(0, itemCount),
                        leadingIcon = {
                            Icon(
                                imageVector = if (notificationsDeliverable) HelloIcons.BellRing else HelloIcons.BellOff,
                                contentDescription = null,
                                tint = if (notificationsDeliverable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        },
                        trailingContent = {
                            Text(
                                text = if (notificationsDeliverable) "On" else "Off",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (notificationsDeliverable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            if (notificationsDeliverable) {
                                runCatching {
                                    context.startActivity(
                                        FollowUpNotificationHelper.createChannelNotificationSettingsIntent(context)
                                    )
                                }
                            } else {
                                showNotificationExplainer = true
                            }
                        }
                    )

                    SettingsItem(
                        title = "Check-in Digest Channel",
                        subtitle = if (digestDeliverable) {
                            "Enabled for quiet-contact digest notifications"
                        } else {
                            "Turned off in Android settings. Tap to manage channel."
                        },
                        shape = shapeFor(1, itemCount),
                        leadingIcon = {
                            Icon(
                                imageVector = if (digestDeliverable) HelloIcons.Bell else HelloIcons.BellOff,
                                contentDescription = null,
                                tint = if (digestDeliverable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        },
                        trailingContent = {
                            Text(
                                text = if (digestDeliverable) "On" else "Off",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (digestDeliverable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    FollowUpNotificationHelper.createChannelNotificationSettingsIntent(
                                        context,
                                        CheckInDigestWorker.CHANNEL_ID
                                    )
                                )
                            }
                        }
                    )

                    if (showExactAlarmRow) {
                        SettingsItem(
                            title = "Exact Reminder Timing",
                            subtitle = if (exactAlarmsGranted) {
                                "Granted: reminders fire at the exact minute"
                            } else {
                                "Optional: standard Doze-safe delivery fires within minutes"
                            },
                            shape = shapeFor(2, itemCount),
                            leadingIcon = {
                                Icon(HelloIcons.Clock, null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Text(
                                    text = if (exactAlarmsGranted) "Exact" else "Standard",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        FollowUpAlarmScheduler.createExactAlarmSettingsIntent(context)
                                    )
                                }
                            }
                        )
                    }
                }
            }

            item {
                val digestOptions = CheckInDigestFrequency.entries
                val showWeekdayRow = uiState.checkInDigestFrequency != CheckInDigestFrequency.OFF
                val totalItems = digestOptions.size + if (showWeekdayRow) 1 else 0
                SettingsSubsection(title = "Check-in Digest") {
                    digestOptions.forEachIndexed { index, option ->
                        SelectableSettingItem(
                            title = option.title,
                            subtitle = option.subtitle,
                            selected = uiState.checkInDigestFrequency == option,
                            onClick = {
                                onEvent(SettingsUiEvent.OnSelectCheckInDigestFrequency(option))
                                if (option != CheckInDigestFrequency.OFF && !notificationsDeliverable) {
                                    showNotificationExplainer = true
                                }
                            },
                            shape = shapeFor(index, totalItems)
                        )
                    }

                    if (showWeekdayRow) {
                        Surface(
                            shape = shapeFor(digestOptions.size, totalItems),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Preferred Digest Day",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DayOfWeek.entries.forEach { day ->
                                        FilterChip(
                                            selected = uiState.checkInDigestWeekday == day,
                                            onClick = { onEvent(SettingsUiEvent.OnSelectCheckInDigestWeekday(day)) },
                                            label = {
                                                Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSubsection(title = "Organic Reconnects") {
                    SwitchSettingItem(
                        title = "Serendipity Prompts",
                        subtitle = "Surface gentle, low-pressure suggestions of quiet contacts on Home",
                        checked = uiState.serendipityPromptsEnabled,
                        onCheckedChange = { onEvent(SettingsUiEvent.OnToggleSerendipityPrompts(it)) },
                        shape = shapeFor(0, 1)
                    )
                }
            }

            item {
                val weekStartOptions = WeekStartDay.entries
                SettingsSubsection(title = "Calendar") {
                    weekStartOptions.forEachIndexed { index, option ->
                        SelectableSettingItem(
                            title = option.title,
                            subtitle = option.subtitle,
                            selected = uiState.firstDayOfWeek == option,
                            onClick = { onEvent(SettingsUiEvent.OnSelectFirstDayOfWeek(option)) },
                            shape = shapeFor(index, weekStartOptions.size)
                        )
                    }
                }
            }
        }
    }

    if (showTimePickerDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = uiState.notificationHour.coerceIn(0, 23),
            initialMinute = uiState.notificationMinute.coerceIn(0, 59),
            is24Hour = is24Hour
        )
        HelloAlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = "Reminder Delivery Time",
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(SettingsUiEvent.OnSetNotificationTime(pickerState.hour, pickerState.minute))
                        showTimePickerDialog = false
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTimePickerDialog = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showNotificationExplainer) {
        val openSettings = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            FollowUpNotificationHelper.hasNotificationPermission(context) ||
            hasRequestedRuntimePermission
        NotificationExplainerDialog(
            openSystemSettings = openSettings,
            onAllowClick = {
                showNotificationExplainer = false
                if (openSettings) {
                    val intent = if (!FollowUpNotificationHelper.hasNotificationPermission(context)) {
                        FollowUpNotificationHelper.createAppNotificationSettingsIntent(context)
                    } else {
                        FollowUpNotificationHelper.createChannelNotificationSettingsIntent(context)
                    }
                    runCatching { context.startActivity(intent) }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasRequestedRuntimePermission = true
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismissClick = { showNotificationExplainer = false }
        )
    }
}
