package com.example.hello.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hello.platform.portability.RestoreMode
import com.example.hello.ui.components.HelloAlertDialog
import com.example.hello.ui.components.HelloIcons
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.TOAST_DURATION_INFORMATIONAL_MS
import com.example.hello.ui.components.showHelloToast

@Composable
fun SettingsDataScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    var showClearSampleConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showReplaceAllConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage ?: return@LaunchedEffect
        onEvent(SettingsUiEvent.OnDismissUserMessage)
        snackbarHostState.showHelloToast(
            message = msg,
            durationMs = TOAST_DURATION_INFORMATIONAL_MS
        )
    }

    val exportBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onEvent(SettingsUiEvent.OnStartExportBundle(uri.toString()))
        }
    }

    val backupSnapshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onEvent(SettingsUiEvent.OnSaveBackupSnapshotToUri(uri.toString()))
        }
    }

    val restoreSnapshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onEvent(SettingsUiEvent.OnRestoreBackupFromUri(uri.toString()))
        }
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
                title = "Data & Portability",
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
                SettingsSubsection(title = "On-Device Database") {
                    Surface(
                        shape = shapeFor(0, 1),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = HelloIcons.Database,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Local SQLite Truth",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DbStatColumn(label = uiState.terminology.pluralTitle, count = uiState.databaseStats.contactsCount)
                                DbStatColumn(label = "Encounters", count = uiState.databaseStats.encountersCount)
                                DbStatColumn(label = "Reminders", count = uiState.databaseStats.upcomingRemindersCount)
                                DbStatColumn(label = "Tags", count = uiState.databaseStats.tagsCount)
                            }
                        }
                    }
                }
            }

            item {
                val totalExportItems = 3
                SettingsSubsection(title = "Export & Backup") {
                    SettingsItem(
                        title = "Export Bundle (.zip)",
                        subtitle = if (uiState.isExporting) {
                            "Assembling JSON, Obsidian Markdown, and CSV..."
                        } else {
                            "Packages JSON schemas, Obsidian notes with frontmatter, and CSV sheets"
                        },
                        shape = shapeFor(0, totalExportItems),
                        leadingIcon = {
                            if (uiState.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(HelloIcons.Download, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        onClick = {
                            if (!uiState.isExporting) {
                                exportBundleLauncher.launch("hello-export-${System.currentTimeMillis()}.zip")
                            }
                        }
                    )

                    SettingsItem(
                        title = "Save Backup Snapshot (.json)",
                        subtitle = "Lossless full-fidelity JSON backup for restoring later",
                        shape = shapeFor(1, totalExportItems),
                        leadingIcon = {
                            Icon(HelloIcons.Download, null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = {
                            backupSnapshotLauncher.launch("hello-backup-${System.currentTimeMillis()}.json")
                        }
                    )

                    SettingsItem(
                        title = "Restore Backup (.json)",
                        subtitle = if (uiState.isRestoring) {
                            "Restoring Backup Snapshot..."
                        } else {
                            "Import a Backup Snapshot in Merge or Replace All mode"
                        },
                        shape = shapeFor(2, totalExportItems),
                        leadingIcon = {
                            if (uiState.isRestoring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(HelloIcons.RotateCcw, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        onClick = {
                            if (!uiState.isRestoring) {
                                restoreSnapshotLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        }
                    )
                }
            }

            item {
                SettingsSubsection(title = "Reset & Cleanup") {
                    SettingsItem(
                        title = "Clear Sample Data",
                        subtitle = "Remove pre-seeded sample contacts while keeping your own entries",
                        shape = shapeFor(0, 2),
                        leadingIcon = {
                            Icon(HelloIcons.RefreshCw, null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { showClearSampleConfirm = true }
                    )

                    SettingsItem(
                        title = "Delete All Data",
                        subtitle = "Permanently wipe all contacts, encounters, reminders, and tags on this device",
                        shape = shapeFor(1, 2),
                        leadingIcon = {
                            Icon(HelloIcons.Trash2, null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { showDeleteAllConfirm = true }
                    )
                }
            }
        }
    }

    val pendingSnapshot = uiState.pendingRestoreSnapshot
    if (pendingSnapshot != null && !showReplaceAllConfirm) {
        HelloAlertDialog(
            onDismissRequest = { onEvent(SettingsUiEvent.OnDismissRestoreDialog) },
            title = "Restore Backup Snapshot",
            text = {
                Text(
                    "Found ${pendingSnapshot.contacts.size} contacts, ${pendingSnapshot.encounters.size} encounters, and ${pendingSnapshot.tags.size} tags. Choose how to apply this backup:"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(SettingsUiEvent.OnConfirmRestoreBackup(RestoreMode.MERGE)) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { onEvent(SettingsUiEvent.OnDismissRestoreDialog) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = { showReplaceAllConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Replace All")
                    }
                }
            }
        )
    }

    if (showReplaceAllConfirm && pendingSnapshot != null) {
        HelloAlertDialog(
            onDismissRequest = { showReplaceAllConfirm = false },
            title = "Replace All Local Data?",
            text = {
                Text(
                    "This will permanently delete your current local records before restoring ${pendingSnapshot.contacts.size} contacts from the Backup Snapshot. Your name and app preferences will be kept."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReplaceAllConfirm = false
                        onEvent(SettingsUiEvent.OnConfirmRestoreBackup(RestoreMode.REPLACE_ALL))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Replace All")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReplaceAllConfirm = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Back")
                }
            }
        )
    }

    if (showClearSampleConfirm) {
        HelloAlertDialog(
            onDismissRequest = { showClearSampleConfirm = false },
            title = "Clear Sample Data?",
            text = {
                Text("Removes the pre-seeded sample contacts and their history. Contacts you added yourself will stay untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearSampleConfirm = false
                        onEvent(SettingsUiEvent.OnClearSampleData)
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Clear Sample Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearSampleConfirm = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteAllConfirm) {
        HelloAlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = "Delete All Data?",
            text = {
                Text("This permanently deletes all contacts, encounters, reminders, and tags from SQLite on this device. Your name, theme, and schedule preferences will be kept.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllConfirm = false
                        onEvent(SettingsUiEvent.OnDeleteAllData)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllConfirm = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DbStatColumn(
    label: String,
    count: Int
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
