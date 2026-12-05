package com.example.hello.ui.contacts

import com.example.hello.R
import com.example.hello.ui.components.EmptyStateIllustration

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.model.ContactSortMode
import com.example.hello.domain.model.ContactSummary
import com.example.hello.domain.model.HelloIconKey
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.domain.model.Tag
import com.example.hello.domain.model.TagColorPalette
import com.example.hello.platform.portability.VCardShareHelper
import com.example.hello.ui.components.ContactCard
import com.example.hello.ui.components.ContactCardExitTransition
import com.example.hello.ui.components.ContactExitType
import com.example.hello.ui.components.CustomizableIcon
import com.example.hello.ui.components.PullToActionNestedScrollConnection
import com.example.hello.ui.components.PullToActionState
import com.example.hello.ui.components.TonalFilterPill
import com.example.hello.ui.components.TonalTagPill
import com.example.hello.ui.components.rememberPullToActionState
import com.example.hello.ui.contacts.components.ContactSelectionActionTray
import com.example.hello.ui.contacts.components.PeopleFavoritesSection
import com.example.hello.ui.contacts.components.PullToActionArchiveHeader
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.home.components.DoodleAvatar
import com.example.hello.ui.navigation.ScrubbablePredictiveBackHandler
import com.example.hello.ui.navigation.predictiveSelectionTrayExit
import com.example.hello.ui.settings.shapeFor
import com.example.hello.ui.theme.ContactExitMotionTokens
import com.example.hello.ui.theme.MotionTokens
import com.example.hello.ui.theme.HelloTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.hello.ui.components.HelloIcons

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    uiState: ContactsUiState,
    onEvent: (ContactsUiEvent) -> Unit,
    onNavigateToHome: () -> Unit = {},
    onNavigateToArchivedContacts: () -> Unit = {},
    onContactClick: (String) -> Unit = { onEvent(ContactsUiEvent.OnContactClick(it)) },
    onAddContactClick: () -> Unit = {},
    terminology: RelationshipTerminology = RelationshipTerminology.DEFAULT,
    isReducedMotion: Boolean = false,
    selectionBackProgress: Float = 0f,
    registerSelectionBackHandler: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pullToActionState = rememberPullToActionState()
    val haptics = LocalHelloHaptics.current
    val exitingContacts = remember { androidx.compose.runtime.mutableStateMapOf<String, ContactExitType>() }
    var localSelectionBackProgress by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val effectiveSelectionBackProgress = if (registerSelectionBackHandler) localSelectionBackProgress else selectionBackProgress

    val pullNestedScrollConnection = remember(pullToActionState, listState, uiState.isSelectionMode, haptics) {
        PullToActionNestedScrollConnection(
            state = pullToActionState,
            coroutineScope = coroutineScope,
            enabled = !uiState.isSelectionMode,
            isAtTop = {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            },
            onTrigger = {
                haptics.perform(SemanticHapticType.MODE_TOGGLE)
                onNavigateToArchivedContacts()
            }
        )
    }

    if (registerSelectionBackHandler) {
        ScrubbablePredictiveBackHandler(
            enabled = uiState.isSelectionMode,
            isReducedMotion = isReducedMotion,
            onProgressChanged = { localSelectionBackProgress = it },
            onCommit = { onEvent(ContactsUiEvent.OnClearSelection) }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(
                    top = WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .asPaddingValues()
                        .calculateTopPadding() + 12.dp
                )
        ) {
            val headerEnterMs = if (isReducedMotion) 0 else 180
            val headerExitMs = if (isReducedMotion) 0 else 130

            // 1. Fixed-height Top Title Row (People <-> N selected)
            AnimatedContent(
                targetState = uiState.isSelectionMode,
                transitionSpec = {
                    fadeIn(tween(headerEnterMs, easing = MotionTokens.StrongEaseOut)) togetherWith
                        fadeOut(tween(headerExitMs, easing = MotionTokens.StrongEaseOut)) using
                        SizeTransform(clip = false)
                },
                label = "ContactsHeaderTransition"
            ) { isSelectionMode ->
                if (isSelectionMode) {
                    ContactsSelectionHeader(
                        selectedCount = uiState.selectedContactIds.size,
                        onClearSelection = { onEvent(ContactsUiEvent.OnClearSelection) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                } else {
                    ContactsTitleHeader(
                        totalCount = uiState.totalCount,
                        terminology = terminology,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. Search Bar & Smart Tag Filter Pills animated as one synchronized unit
            val activeTagFilters = uiState.selectedTags
            val activeTagFilter = activeTagFilters.joinToString(", ").ifBlank { null }
            AnimatedVisibility(
                visible = !uiState.isSelectionMode,
                enter = expandVertically(
                    animationSpec = tween(headerEnterMs, easing = MotionTokens.StrongEaseOut),
                    expandFrom = Alignment.Top
                ) + slideInVertically(
                    animationSpec = tween(headerEnterMs, easing = MotionTokens.StrongEaseOut),
                    initialOffsetY = { -it / 4 }
                ) + fadeIn(
                    animationSpec = tween(headerEnterMs, easing = MotionTokens.StrongEaseOut)
                ),
                exit = shrinkVertically(
                    animationSpec = tween(headerExitMs, easing = MotionTokens.StrongEaseOut),
                    shrinkTowards = Alignment.Top
                ) + slideOutVertically(
                    animationSpec = tween(headerExitMs, easing = MotionTokens.StrongEaseOut),
                    targetOffsetY = { -it / 4 }
                ) + fadeOut(
                    animationSpec = tween(headerExitMs, easing = MotionTokens.StrongEaseOut)
                ),
                label = "ContactsSearchAndFiltersTransition"
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ContactsSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = { onEvent(ContactsUiEvent.OnSearchQueryChange(it)) },
                        onClear = { onEvent(ContactsUiEvent.OnClearSearch) },
                        terminology = terminology,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp)
                    )
                    ContactsFilterBar(
                        selectedTags = activeTagFilters,
                        smartFilterTags = uiState.smartFilterTags,
                        availableTags = uiState.availableTags,
                        onSelectTag = { onEvent(ContactsUiEvent.OnSelectTag(it)) },
                        sortMode = uiState.sortMode,
                        onToggleSort = { onEvent(ContactsUiEvent.OnToggleSortMode(it)) },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // Scroll-Driven Archive Reveal Header (Pull-to-action)
            PullToActionArchiveHeader(state = pullToActionState)

            val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // 3. Contacts List View or Empty State (always hosted in LazyColumn so pull-to-archive stays active)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(pullNestedScrollConnection),
                contentPadding = PaddingValues(bottom = 120.dp + navBarBottomInset),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (uiState.contacts.isEmpty()) {
                    val isFilterActive = uiState.searchQuery.isNotBlank() || activeTagFilters.isNotEmpty()
                    item(
                        key = "contacts_empty_state",
                        contentType = "empty_state"
                    ) {
                        ContactsEmptyState(
                            isFilterActive = isFilterActive,
                            query = uiState.searchQuery,
                            selectedTag = activeTagFilter,
                            terminology = terminology,
                            archivedCount = uiState.archivedContacts.size,
                            onClearFilters = { onEvent(ContactsUiEvent.OnClearFilters) },
                            onAddContactClick = onAddContactClick,
                            onOpenArchive = onNavigateToArchivedContacts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 32.dp)
                        )
                    }
                } else {
                    if (!uiState.isSelectionMode && uiState.searchQuery.isBlank() && activeTagFilters.isEmpty() && uiState.favoriteContacts.isNotEmpty()) {
                        item(
                            key = "people_favorites_strip",
                            contentType = "favorites_strip"
                        ) {
                            PeopleFavoritesSection(
                                favorites = uiState.favoriteContacts,
                                onContactClick = onContactClick,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                    }

                    uiState.groupedContacts.forEach { (header, contactsInGroup) ->
                        stickyHeader(
                            key = "header-$header",
                            contentType = "group_header"
                        ) {
                            ContactGroupHeader(
                                title = header,
                                count = contactsInGroup.size,
                                modifier = Modifier.animateItem(
                                    placementSpec = ContactExitMotionTokens.placementSpringSpec()
                                )
                            )
                        }

                        itemsIndexed(
                            items = contactsInGroup,
                            key = { _, contact -> contact.id },
                            contentType = { _, _ -> "contact_card" }
                        ) { index, contact ->
                            val isSelected = contact.id in uiState.selectedContactIds
                            val exitType = exitingContacts[contact.id] ?: ContactExitType.NONE

                            ContactCardExitTransition(
                                exitType = exitType,
                                isReducedMotion = isReducedMotion,
                                modifier = Modifier.animateItem(
                                    placementSpec = ContactExitMotionTokens.placementSpringSpec()
                                )
                            ) {
                                ContactCard(
                                    contact = contact,
                                    isSelected = isSelected,
                                    shape = if (isSelected) RoundedCornerShape(24.dp) else shapeFor(index, contactsInGroup.size),
                                    onClick = {
                                        if (uiState.isSelectionMode) {
                                            onEvent(ContactsUiEvent.OnToggleSelectContact(contact.id))
                                        } else {
                                            onContactClick(contact.id)
                                        }
                                    },
                                    onLongClick = {
                                        haptics.perform(SemanticHapticType.EDIT_ENTRY)
                                        onEvent(ContactsUiEvent.OnContactLongClick(contact.id))
                                    },
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Tray on the right edge
        AnimatedVisibility(
            visible = uiState.isSelectionMode,
            enter = com.example.hello.ui.components.selectionTrayEnterTransition(isReducedMotion),
            exit = com.example.hello.ui.components.selectionTrayExitTransition(isReducedMotion),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .predictiveSelectionTrayExit { effectiveSelectionBackProgress }
        ) {
            ContactSelectionActionTray(
                onShareClick = {
                    val selectedContacts = uiState.contacts.filter { it.id in uiState.selectedContactIds }
                    VCardShareHelper.shareVCard(context, selectedContacts)
                },
                onArchiveClick = {
                    onEvent(ContactsUiEvent.OnRequestArchiveSelected)
                },
                onDeleteClick = {
                    onEvent(ContactsUiEvent.OnRequestDeleteSelected)
                },
                onSelectAllClick = {
                    onEvent(ContactsUiEvent.OnSelectAllVisibleContacts)
                }
            )
        }

        // Batch Archive Confirmation Dialog
        if (uiState.isArchiveConfirmationVisible) {
            val count = uiState.selectedContactIds.size
            AlertDialog(
                onDismissRequest = { onEvent(ContactsUiEvent.OnDismissArchiveDialog) },
                title = {
                    Text(
                        text = "Archive $count contact${if (count > 1) "s" else ""}?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Text(
                        text = "Archived ${terminology.pluralTitle.lowercase()} are moved out of your active directory and can be restored anytime.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptics.perform(SemanticHapticType.DESTRUCTIVE_ACTION)
                            val toArchive = uiState.selectedContactIds.toList()
                            toArchive.forEach { id -> exitingContacts[id] = ContactExitType.ARCHIVE }
                            coroutineScope.launch {
                                val delayMs = if (isReducedMotion) 0L else ContactExitMotionTokens.ARCHIVE_EXIT_FADE_DURATION_MS.toLong()
                                if (delayMs > 0) delay(delayMs)
                                onEvent(ContactsUiEvent.OnConfirmArchiveSelected)
                                toArchive.forEach { id -> exitingContacts.remove(id) }
                            }
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Archive")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onEvent(ContactsUiEvent.OnDismissArchiveDialog) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }

        // Batch Deletion Confirmation Dialog
        if (uiState.isDeleteConfirmationVisible) {
            val count = uiState.selectedContactIds.size
            AlertDialog(
                onDismissRequest = { onEvent(ContactsUiEvent.OnDismissDeleteDialog) },
                title = {
                    Text(
                        text = "Delete $count contact${if (count > 1) "s" else ""}?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Text(
                        text = "All notes, memories, and reminders associated with these contacts will be permanently removed.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptics.perform(SemanticHapticType.DESTRUCTIVE_ACTION)
                            val toDelete = uiState.selectedContactIds.toList()
                            toDelete.forEach { id -> exitingContacts[id] = ContactExitType.DELETE }
                            coroutineScope.launch {
                                val delayMs = if (isReducedMotion) 0L else ContactExitMotionTokens.DELETE_EXIT_FADE_DURATION_MS.toLong()
                                if (delayMs > 0) delay(delayMs)
                                onEvent(ContactsUiEvent.OnConfirmDeleteSelected)
                                toDelete.forEach { id -> exitingContacts.remove(id) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onEvent(ContactsUiEvent.OnDismissDeleteDialog) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
private fun ContactsSelectionHeader(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$selectedCount selected",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        FilledIconButton(
            onClick = onClearSelection,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = HelloIcons.X,
                contentDescription = "Cancel selection",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ContactsTitleHeader(
    totalCount: Int,
    terminology: RelationshipTerminology,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = terminology.pluralTitle,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = "$totalCount",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ContactsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    terminology: RelationshipTerminology,
    modifier: Modifier = Modifier
) {
    // Material 3 Expressive Pill Search Bar (Zero Border, surfaceContainer)
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = terminology.searchPlaceholder(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = HelloIcons.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = HelloIcons.X,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun ContactsFilterBar(
    selectedTags: Set<String>,
    smartFilterTags: List<String>,
    availableTags: List<Tag> = emptyList(),
    onSelectTag: (String?) -> Unit,
    sortMode: ContactSortMode,
    onToggleSort: (ContactSortMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val sortEdgeFadeBrush = remember(backgroundColor) {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                0.55f to backgroundColor.copy(alpha = 0.82f),
                1f to backgroundColor
            )
        )
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        // Full-width horizontal scrolling Smart #tag Filter Pills
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "filter-all") {
                val isAllSelected = selectedTags.isEmpty()
                TonalFilterPill(
                    label = "All",
                    isSelected = isAllSelected,
                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onSelectTag(null) }
                )
            }

            items(
                items = smartFilterTags,
                key = { it }
            ) { tagName ->
                val cleanTagName = tagName.removePrefix("#")
                val isSelected = selectedTags.any { it.equals(cleanTagName, ignoreCase = true) }
                val customTag = availableTags.firstOrNull { it.name.equals(cleanTagName, ignoreCase = true) }
                val tagColorHex = customTag?.colorHex ?: TagColorPalette.getDeterministicColorHex(cleanTagName)
                val tag = customTag?.copy(name = cleanTagName) ?: Tag(
                    id = "filter-$cleanTagName",
                    name = cleanTagName,
                    colorHex = tagColorHex
                )
                TonalTagPill(
                    tag = tag,
                    isSelected = isSelected,
                    onClick = {
                        onSelectTag(cleanTagName)
                    }
                )
            }
        }

        // Trailing Sort Button with Smooth Left-Edge Gradient Fade
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            // Horizontal gradient fade scrim from transparent to background color (cached per backgroundColor, RAM-147)
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(48.dp)
                    .background(sortEdgeFadeBrush)
            )

            // Solid container behind Sort Toggle (guarantees no scrolling chips bleed through, 48dp touch height)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .background(backgroundColor)
                    .padding(end = 20.dp)
                    .height(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val next = if (sortMode == ContactSortMode.ALPHABETICAL) {
                            ContactSortMode.RECENTLY_ENCOUNTERED
                        } else {
                            ContactSortMode.ALPHABETICAL
                        }
                        onToggleSort(next)
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .animateContentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = HelloIcons.Filter,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sortMode.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactGroupHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun MinimalistContactRow(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp)
) {
    ContactCard(
        contact = contact,
        onClick = onClick,
        shape = shape,
        modifier = modifier
    )
}

@Composable
fun ContactsEmptyState(
    isFilterActive: Boolean,
    query: String,
    terminology: RelationshipTerminology,
    onClearFilters: () -> Unit,
    onAddContactClick: () -> Unit,
    selectedTag: String? = null,
    archivedCount: Int = 0,
    onOpenArchive: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isAllArchived = !isFilterActive && archivedCount > 0

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmptyStateIllustration(
                drawableRes = when {
                    isFilterActive -> R.drawable.ic_empty_search
                    isAllArchived -> R.drawable.ic_empty_archived
                    else -> R.drawable.ic_empty_directory
                },
                height = if (isFilterActive) 116.dp else 120.dp
            )

            Text(
                text = when {
                    isFilterActive -> "No matching ${terminology.pluralTitle.lowercase()}"
                    isAllArchived -> "All ${terminology.pluralTitle.lowercase()} are archived"
                    else -> terminology.emptyDirectoryTitle()
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    isFilterActive -> when {
                        query.isNotBlank() ->
                            "No ${terminology.pluralTitle.lowercase()} found matching \"$query\". Try a different keyword or reset filters."
                        selectedTag != null ->
                            terminology.emptyTagFilterMessage(selectedTag)
                        else ->
                            "No ${terminology.pluralTitle.lowercase()} match your active filter."
                    }
                    isAllArchived ->
                        "Restore someone from your archive anytime, or add someone new."
                    else ->
                        "Your list is ready! Start adding ${terminology.pluralTitle.lowercase()}, organizing with tags, and saving memories."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when {
                isFilterActive -> {
                    Button(
                        onClick = onClearFilters,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Clear filters", style = MaterialTheme.typography.labelMedium)
                    }
                }
                isAllArchived -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = onOpenArchive,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = HelloIcons.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "View Archive ($archivedCount)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                        TextButton(
                            onClick = onAddContactClick,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = terminology.addActionTitle(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = onAddContactClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = terminology.emptyDirectoryPrompt(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Previews
// -------------------------------------------------------------

@Preview(name = "Contacts Screen Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun ContactsScreenLightPreview() {
    val sampleState = ContactsViewModel.computeState(
        searchQuery = "",
        sortMode = ContactSortMode.ALPHABETICAL,
        contacts = ContactsViewModel.createSampleContacts()
    )
    HelloTheme(darkTheme = false) {
        ContactsScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Contacts Screen Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 844)
@Composable
fun ContactsScreenDarkPreview() {
    val sampleState = ContactsViewModel.computeState(
        searchQuery = "",
        sortMode = ContactSortMode.ALPHABETICAL,
        contacts = ContactsViewModel.createSampleContacts()
    )
    HelloTheme(darkTheme = true) {
        ContactsScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Contacts Selection Mode Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun ContactsSelectionModeLightPreview() {
    val sampleContacts = ContactsViewModel.createSampleContacts()
    val sampleState = ContactsViewModel.computeState(
        searchQuery = "",
        sortMode = ContactSortMode.ALPHABETICAL,
        contacts = sampleContacts,
        selectedContactIds = setOf(sampleContacts[0].id, sampleContacts[1].id)
    )
    HelloTheme(darkTheme = false) {
        ContactsScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Contacts Empty State", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun ContactsScreenEmptyPreview() {
    val emptyState = ContactsUiState(
        searchQuery = "Unknown Person",
        contacts = emptyList(),
        groupedContacts = emptyMap()
    )
    HelloTheme(darkTheme = false) {
        ContactsScreen(
            uiState = emptyState,
            onEvent = {},
            terminology = RelationshipTerminology.FRIENDS
        )
    }
}
