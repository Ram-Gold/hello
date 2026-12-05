package com.example.hello.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.model.ContactSummary
import com.example.hello.domain.model.Tag

/**
 * Material 3 Expressive connected Contact Card matching Settings styling (ADR-0008):
 * - Surface color: surfaceContainer with 0dp elevation and zero borders
 * - When isSelected: decoupled to RoundedCornerShape(24.dp) on all four corners,
 *   MaterialTheme.colorScheme.errorContainer background, animated checkmark badge on avatar.
 * - 56dp circular avatar container with SelectableAvatarBadge
 * - 3-tier hierarchy:
 *     1. Header: Name + Date tonal pill badge (surfaceContainerHigh) + subtle chevron
 *     2. Body: Contextual Notes preview (adaptive collapse if blank)
 *     3. Footer: Tag pills (#tag with color dot)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactCard(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val cardShape = if (isSelected) RoundedCornerShape(24.dp) else shape
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryContentColor = if (isSelected) {
        MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = cardShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // 1. 56dp Circular Avatar with Selection Badge
            SelectableAvatarBadge(
                isSelected = isSelected,
                initials = contact.avatarInitials,
                bgIndex = contact.avatarBgIndex,
                size = 56.dp,
                shape = CircleShape,
                photoUri = contact.photoUri
            )

            // 2. Structured Information Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Tier 1: Contact Name + quiet Recency label (GLOSSARY.md) + subtle chevron
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    val recencyLabel = contact.lastEncounterText?.trim().orEmpty()
                    if (recencyLabel.isNotEmpty()) {
                        Text(
                            text = recencyLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = secondaryContentColor.copy(alpha = 0.78f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = HelloIcons.ChevronRight,
                        contentDescription = null,
                        tint = if (isSelected) {
                            secondaryContentColor.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Tier 2: Role / Context Description (Strict 1 line, Adaptive collapse if blank)
                val contextText = contact.contextSubtitle.ifBlank { contact.notes }
                if (contextText.isNotBlank()) {
                    Text(
                        text = contextText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Tier 3: Unified Tonal Tag Pills (single-row guarantee)
                val visibleTags = contact.tags.take(2)
                val extraTagsCount = (contact.tags.size - visibleTags.size).coerceAtLeast(0)

                if (visibleTags.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        visibleTags.forEach { tag ->
                            TonalTagPill(
                                tag = tag
                            )
                        }

                        if (extraTagsCount > 0) {
                            Surface(
                                shape = TagPillDefaults.UnselectedShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.height(TagPillDefaults.Height)
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = TagPillDefaults.HorizontalPadding,
                                        vertical = TagPillDefaults.VerticalPadding
                                    ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+$extraTagsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact minimalist tonal pill displaying clean tag name.
 */
@Composable
fun ContactTagPill(
    tag: Tag,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    TonalTagPill(
        tag = tag,
        modifier = modifier
    )
}
