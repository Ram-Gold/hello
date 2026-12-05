package com.example.hello.ui.contacts

import com.example.hello.R
import com.example.hello.ui.components.EmptyStateIllustration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import com.example.hello.ui.settings.shapeFor
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.model.ContactSummary
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.ui.components.ContactCardExitTransition
import com.example.hello.ui.components.ContactExitType
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.home.components.DoodleAvatar
import com.example.hello.ui.theme.ContactExitMotionTokens
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.hello.ui.components.HelloIcons

/**
 * Dedicated full-screen destination displaying archived contacts.
 *
 * Allows reviewing all archived individuals and restoring them into the active
 * relationship directory with instant reactive updates and toast undo.
 */
@Composable
fun ArchivedContactsScreen(
    contacts: List<ContactSummary>,
    onRestoreContact: (String) -> Unit,
    onNavigateBack: () -> Unit,
    terminology: RelationshipTerminology = RelationshipTerminology.DEFAULT,
    isReducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val exitingContacts = remember { mutableStateMapOf<String, ContactExitType>() }

    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .asPaddingValues()
                    .calculateTopPadding()
            )
    ) {
        // Top App Bar
        ArchivedContactsTopBar(
            title = "Archived ${terminology.pluralTitle}",
            count = contacts.size,
            onNavigateBack = onNavigateBack,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        if (contacts.isEmpty()) {
            ArchivedContactsEmptyState(
                terminology = terminology,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = 32.dp + navBarBottomPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 24.dp + navBarBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(contacts, key = { _, contact -> contact.id }) { index, contact ->
                    val exitType = exitingContacts[contact.id] ?: ContactExitType.NONE

                    ContactCardExitTransition(
                        exitType = exitType,
                        isReducedMotion = isReducedMotion,
                        modifier = Modifier.animateItem(
                            placementSpec = ContactExitMotionTokens.placementSpringSpec()
                        )
                    ) {
                        ArchivedContactCard(
                            contact = contact,
                            shape = shapeFor(index, contacts.size),
                            onRestore = {
                                val delayMs = if (isReducedMotion) 0L else ContactExitMotionTokens.RESTORE_EXIT_FADE_DURATION_MS.toLong()
                                exitingContacts[contact.id] = ContactExitType.RESTORE
                                coroutineScope.launch {
                                    if (delayMs > 0) delay(delayMs)
                                    onRestoreContact(contact.id)
                                    exitingContacts.remove(contact.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedContactsTopBar(
    title: String,
    count: Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledIconButton(
            onClick = onNavigateBack,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = HelloIcons.ArrowLeft,
                contentDescription = "Back",
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ArchivedContactCard(
    contact: ContactSummary,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp)
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DoodleAvatar(
                    initials = contact.avatarInitials,
                    bgIndex = contact.avatarBgIndex,
                    size = 44.dp,
                    photoUri = contact.photoUri
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (contact.contextSubtitle.isNotBlank()) {
                        Text(
                            text = contact.contextSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            val haptics = LocalHelloHaptics.current
            FilledIconButton(
                onClick = {
                    haptics.perform(SemanticHapticType.SUCCESS_CONFIRMATION)
                    onRestore()
                },
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = HelloIcons.RotateCcw,
                    contentDescription = "Restore ${contact.name}",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ArchivedContactsEmptyState(
    terminology: RelationshipTerminology,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmptyStateIllustration(
                drawableRes = R.drawable.ic_empty_archived,
                height = 132.dp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "No archived ${terminology.pluralTitle.lowercase()}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Cards you archive will appear here safely until restored.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

