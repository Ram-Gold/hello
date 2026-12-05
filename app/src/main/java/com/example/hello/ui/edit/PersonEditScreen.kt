package com.example.hello.ui.edit

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.hello.ui.components.BirthdayInputUtils
import com.example.hello.ui.components.HelloDatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.hello.ui.components.ClearTextTrailingIcon
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.bringIntoViewOnFocus
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.mock.MockDataProvider
import com.example.hello.domain.model.Tag
import com.example.hello.ui.components.TagPillDefaults
import com.example.hello.ui.components.TonalTagPill
import com.example.hello.ui.components.tactilePressScale
import com.example.hello.domain.model.extractAlphanumericInitials
import com.example.hello.ui.components.CustomizableIcon
import com.example.hello.ui.components.FeatherIconSize
import com.example.hello.ui.edit.components.AvatarCropDialog
import com.example.hello.ui.home.components.DoodleAvatar
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.components.HelloIcons

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonEditScreen(
    uiState: PersonEditUiState,
    onEvent: (PersonEditUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    onLifecycleSuccess: (isArchived: Boolean) -> Unit = {},
    onOpenAvatarPlayground: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val nameRequester = remember { BringIntoViewRequester() }
    val aliasRequester = remember { BringIntoViewRequester() }
    val roleRequester = remember { BringIntoViewRequester() }
    val companyRequester = remember { BringIntoViewRequester() }
    val phoneRequester = remember { BringIntoViewRequester() }
    val emailRequester = remember { BringIntoViewRequester() }
    val notesRequester = remember { BringIntoViewRequester() }
    val haptics = LocalHelloHaptics.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onEvent(PersonEditUiEvent.OnPhotoSelected(uri?.toString()))
    }

    // Intercept back key if unsaved modifications exist
    BackHandler(enabled = uiState.isModified) {
        onEvent(PersonEditUiEvent.OnBackClick)
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            haptics.perform(SemanticHapticType.SUCCESS_CONFIRMATION)
            onSaveSuccess()
        }
    }

    LaunchedEffect(uiState.isArchivedCompleted, uiState.isDeletedCompleted) {
        if (uiState.isArchivedCompleted) {
            onLifecycleSuccess(true)
        } else if (uiState.isDeletedCompleted) {
            onLifecycleSuccess(false)
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onEvent(PersonEditUiEvent.OnDismissUserMessage)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Edit Contact",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.isModified) {
                            onEvent(PersonEditUiEvent.OnBackClick)
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = HelloIcons.ArrowLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    val saveInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Button(
                        onClick = { onEvent(PersonEditUiEvent.OnSaveClick) },
                        enabled = uiState.canSave && uiState.isModified,
                        interactionSource = saveInteraction,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .tactilePressScale(saveInteraction, enabled = uiState.canSave && uiState.isModified)
                    ) {
                        Text(
                            text = "Save",
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = {
            HelloToastHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .imePadding()
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + HelloToastDefaults.BOTTOM_MARGIN_DP)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Contact Avatar Header with symmetric flanking Notionist & Photo buttons (ADR-0035)
            PhotoPickerSection(
                photoUri = uiState.photoUri,
                isNotionistAvatar = !uiState.notionistConfig.isNullOrBlank(),
                initials = extractAlphanumericInitials(uiState.name),
                onOpenAvatarPlayground = {
                    haptics.perform(SemanticHapticType.EDIT_ENTRY)
                    onOpenAvatarPlayground()
                },
                onPickPhoto = {
                    haptics.perform(SemanticHapticType.EDIT_ENTRY)
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemovePhoto = { onEvent(PersonEditUiEvent.OnRemovePhoto) }
            )

            // Section 1: Identity
            EditFormSectionCard(title = "IDENTITY") {
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = { onEvent(PersonEditUiEvent.OnNameChange(it)) },
                    label = { Text("Full Name *") },
                    leadingIcon = {
                        Icon(
                            imageVector = HelloIcons.User,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.name,
                            onClear = { onEvent(PersonEditUiEvent.OnNameChange("")) },
                            contentDescription = "Clear full name"
                        )
                    },
                    singleLine = true,
                    isError = uiState.name.isBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, nameRequester)
                )

                AliasesChipManager(
                    aliases = uiState.aliases,
                    aliasInput = uiState.aliasInput,
                    onInputChange = { onEvent(PersonEditUiEvent.OnAliasInputChange(it)) },
                    onAddAlias = { onEvent(PersonEditUiEvent.OnAddAlias(it)) },
                    onRemoveAlias = { onEvent(PersonEditUiEvent.OnRemoveAlias(it)) },
                    coroutineScope = coroutineScope,
                    bringIntoViewRequester = aliasRequester
                )
            }

            // Section 2: Work & Birthday
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            var showDatePicker by remember { mutableStateOf(false) }
            val openDatePicker = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                showDatePicker = true
            }

            if (showDatePicker) {
                HelloDatePickerDialog(
                    initialDate = uiState.birthday,
                    onConfirm = { picked ->
                        onEvent(PersonEditUiEvent.OnBirthdayChange(picked))
                    },
                    onDismissRequest = { showDatePicker = false },
                    restrictToPastDates = true
                )
            }

            EditFormSectionCard(title = "WORK & BIRTHDAY") {
                OutlinedTextField(
                    value = uiState.role,
                    onValueChange = { onEvent(PersonEditUiEvent.OnRoleChange(it)) },
                    label = { Text("Role / Title") },
                    leadingIcon = {
                        Icon(
                            imageVector = HelloIcons.Briefcase,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.role,
                            onClear = { onEvent(PersonEditUiEvent.OnRoleChange("")) },
                            contentDescription = "Clear role"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, roleRequester)
                )

                OutlinedTextField(
                    value = uiState.company,
                    onValueChange = { onEvent(PersonEditUiEvent.OnCompanyChange(it)) },
                    label = {
                        Text(
                            text = "Company",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = HelloIcons.Building,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.company,
                            onClear = { onEvent(PersonEditUiEvent.OnCompanyChange("")) },
                            contentDescription = "Clear company"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, companyRequester)
                )

                val displayBirthday = BirthdayInputUtils.formatHumanReadable(uiState.birthday)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = openDatePicker)
                ) {
                    OutlinedTextField(
                        value = displayBirthday,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Birthday") },
                        placeholder = { Text("Select birthday from calendar...") },
                        leadingIcon = {
                            IconButton(onClick = openDatePicker) {
                                Icon(
                                    imageVector = HelloIcons.Gift,
                                    contentDescription = "Select birthday from date picker",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        trailingIcon = {
                            ClearTextTrailingIcon(
                                value = displayBirthday,
                                onClear = { onEvent(PersonEditUiEvent.OnBirthdayChange(null)) },
                                contentDescription = "Clear birthday"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledLeadingIconColor = MaterialTheme.colorScheme.primary,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (uiState.birthday != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Birthday reminder",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Notify on the day and show 30 days ahead",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.birthdayReminderEnabled,
                            onCheckedChange = { enabled ->
                                haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                onEvent(PersonEditUiEvent.OnBirthdayReminderEnabledChange(enabled))
                            }
                        )
                    }
                }
            }

            // Section 3: Contact Info
            EditFormSectionCard(title = "CONTACT INFO") {
                OutlinedTextField(
                    value = uiState.phone,
                    onValueChange = { onEvent(PersonEditUiEvent.OnPhoneChange(it)) },
                    label = { Text("Phone Number") },
                    leadingIcon = {
                        Icon(
                            imageVector = HelloIcons.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.phone,
                            onClear = { onEvent(PersonEditUiEvent.OnPhoneChange("")) },
                            contentDescription = "Clear phone number"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = uiState.phoneError != null,
                    supportingText = uiState.phoneError?.let { errorText ->
                        { Text(text = errorText) }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, phoneRequester)
                )

                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = { onEvent(PersonEditUiEvent.OnEmailChange(it)) },
                    label = { Text("Email Address") },
                    leadingIcon = {
                        Icon(
                            imageVector = HelloIcons.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.email,
                            onClear = { onEvent(PersonEditUiEvent.OnEmailChange("")) },
                            contentDescription = "Clear email address"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, emailRequester)
                )
            }

            // Section 4: Notes & Tags
            EditFormSectionCard(title = "NOTES & TAGS") {
                OutlinedTextField(
                    value = uiState.notes,
                    onValueChange = { onEvent(PersonEditUiEvent.OnNotesChange(it)) },
                    label = { Text("Relationship Notes & Context") },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = uiState.notes,
                            onClear = { onEvent(PersonEditUiEvent.OnNotesChange("")) },
                            contentDescription = "Clear notes"
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(coroutineScope, notesRequester)
                )

                TagsManager(
                    availableTags = uiState.availableTags,
                    selectedTagIds = uiState.selectedTagIds,
                    onToggleTag = { onEvent(PersonEditUiEvent.OnToggleTag(it)) },
                    onOpenNewTagDialog = { onEvent(PersonEditUiEvent.OnShowNewTagDialog(true)) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Bottom Lifecycle & Destructive Actions
            LifecycleActionsCard(
                onArchiveClick = { onEvent(PersonEditUiEvent.OnShowArchiveDialog) },
                onDeleteClick = { onEvent(PersonEditUiEvent.OnShowDeleteDialog) }
            )

            Spacer(modifier = Modifier.height(80.dp))
        }
        }
    }

    // Discard Changes Dialog
    if (uiState.showDiscardDialog) {
        com.example.hello.ui.components.HelloAlertDialog(
            onDismissRequest = { onEvent(PersonEditUiEvent.OnDismissDiscardDialog) },
            title = "Discard changes?",
            text = { Text("You have unsaved edits. Are you sure you want to discard them?", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(PersonEditUiEvent.OnConfirmDiscard)
                        onNavigateBack()
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(PersonEditUiEvent.OnDismissDiscardDialog) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Keep Editing")
                }
            }
        )
    }

    // Archive Dialog
    if (uiState.showArchiveDialog) {
        com.example.hello.ui.components.HelloAlertDialog(
            onDismissRequest = { onEvent(PersonEditUiEvent.OnDismissArchiveDialog) },
            title = "Archive ${uiState.name}?",
            text = {
                Text(
                    "Say Hi suggestions for this contact will be paused, and they will be moved to your archived contacts.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.perform(SemanticHapticType.DESTRUCTIVE_ACTION)
                        onEvent(PersonEditUiEvent.OnConfirmArchive)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text("Archive")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(PersonEditUiEvent.OnDismissArchiveDialog) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (uiState.showDeleteDialog) {
        com.example.hello.ui.components.HelloAlertDialog(
            onDismissRequest = { onEvent(PersonEditUiEvent.OnDismissDeleteDialog) },
            title = "Permanently delete ${uiState.name}?",
            text = {
                Text(
                    "This will permanently remove this contact and all saved memories from your device. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.perform(SemanticHapticType.DESTRUCTIVE_ACTION)
                        onEvent(PersonEditUiEvent.OnConfirmDelete)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(PersonEditUiEvent.OnDismissDeleteDialog) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // New Tag Dialog
    if (uiState.showNewTagDialog) {
        var newTagName by remember { mutableStateOf("") }
        com.example.hello.ui.components.HelloAlertDialog(
            onDismissRequest = { onEvent(PersonEditUiEvent.OnShowNewTagDialog(false)) },
            title = "Add New Tag",
            text = {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text("Tag Name") },
                    trailingIcon = {
                        ClearTextTrailingIcon(
                            value = newTagName,
                            onClear = { newTagName = "" },
                            contentDescription = "Clear tag name"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newTagName.trim().removePrefix("#")
                        if (clean.isNotBlank()) {
                            onEvent(PersonEditUiEvent.OnCreateTag(clean))
                        }
                    },
                    enabled = newTagName.isNotBlank(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(PersonEditUiEvent.OnShowNewTagDialog(false)) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Interactive 1:1 Circular Avatar Cropper
    uiState.pendingCropUri?.let { cropSourceUri ->
        AvatarCropDialog(
            sourceUri = cropSourceUri,
            onConfirmCrop = { croppedBytes ->
                onEvent(PersonEditUiEvent.OnPhotoCropped(croppedBytes))
            },
            onCancel = {
                onEvent(PersonEditUiEvent.OnCancelCrop)
            },
            onDecodeFailed = {
                onEvent(PersonEditUiEvent.OnPhotoDecodeFailed)
            }
        )
    }
}

@Composable
private fun PhotoPickerSection(
    photoUri: String?,
    isNotionistAvatar: Boolean,
    initials: String,
    onOpenAvatarPlayground: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Opt-in Illustrated Avatar Editor button
            AvatarSourceActionButton(
                icon = HelloIcons.Smile,
                label = "Illustrated",
                contentDescription = "Customize illustrated avatar",
                isActive = photoUri != null && isNotionistAvatar,
                onClick = onOpenAvatarPlayground
            )

            // Center: 96dp circular Contact Avatar (opens active source on tap)
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClick = {
                            if (photoUri != null && isNotionistAvatar) {
                                onOpenAvatarPlayground()
                            } else {
                                onPickPhoto()
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                DoodleAvatar(
                    initials = initials,
                    bgIndex = 0,
                    size = 96.dp,
                    shape = CircleShape,
                    photoUri = photoUri
                )
            }

            // Right: Choose photo from gallery
            AvatarSourceActionButton(
                icon = HelloIcons.Camera,
                label = "Photo",
                contentDescription = "Choose photo",
                isActive = photoUri != null && !isNotionistAvatar,
                onClick = onPickPhoto
            )
        }

        if (photoUri != null) {
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = onRemovePhoto) {
                Text(
                    text = "Remove avatar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Choose a photo or create an illustrated avatar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AvatarSourceActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditFormSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AliasesChipManager(
    aliases: List<String>,
    aliasInput: String,
    onInputChange: (String) -> Unit,
    onAddAlias: (String) -> Unit,
    onRemoveAlias: (String) -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "NICKNAMES",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (aliases.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing),
                verticalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing)
            ) {
                aliases.forEach { alias ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            Text(
                                text = alias,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onRemoveAlias(alias) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = HelloIcons.X,
                                    contentDescription = "Remove alias",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = aliasInput,
            onValueChange = onInputChange,
            placeholder = { Text("Add a nickname (e.g. S-Lin)") },
            trailingIcon = {
                ClearTextTrailingIcon(
                    value = aliasInput,
                    onClear = { onInputChange("") },
                    contentDescription = "Clear nickname input"
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (aliasInput.isNotBlank()) onAddAlias(aliasInput)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (coroutineScope != null && bringIntoViewRequester != null) {
                        Modifier.bringIntoViewOnFocus(coroutineScope, bringIntoViewRequester)
                    } else Modifier
                )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsManager(
    availableTags: List<Tag>,
    selectedTagIds: Set<String>,
    onToggleTag: (String) -> Unit,
    onOpenNewTagDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TAGS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenNewTagDialog)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = HelloIcons.Plus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "New Tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing),
            verticalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing)
        ) {
            availableTags.forEach { tag ->
                val isSelected = tag.id in selectedTagIds
                TonalTagPill(
                    tag = tag,
                    isSelected = isSelected,
                    onClick = { onToggleTag(tag.id) },
                    enforceMinTouchTarget = false
                )
            }
        }
    }
}

@Composable
private fun LifecycleActionsCard(
    onArchiveClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "MANAGE CONTACT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Archive Button
            OutlinedButton(
                onClick = onArchiveClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = HelloIcons.Archive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Archive Contact")
            }

            // Delete Button
            Button(
                onClick = onDeleteClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = HelloIcons.Trash2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Delete Contact Permanently",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(name = "Person Edit Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PersonEditScreenPreview() {
    HelloTheme(darkTheme = false) {
        PersonEditScreen(
            uiState = PersonEditUiState(
                name = "Sarah Lin",
                aliases = listOf("S-Lin", "Sarah"),
                phone = "+1 (555) 234-5678",
                email = "sarah.lin@example.com",
                notes = "Co-founder & Staff Engineer.",
                availableTags = MockDataProvider.tags
            ),
            onEvent = {},
            onNavigateBack = {},
            onSaveSuccess = {},
            onLifecycleSuccess = {}
        )
    }
}
