package com.example.hello.ui.home.components

import com.example.hello.R
import com.example.hello.ui.components.EmptyStateIllustration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.model.HelloIconKey
import com.example.hello.domain.model.UpcomingAlert
import com.example.hello.ui.components.CustomizableIcon
import com.example.hello.ui.components.tactilePressScale
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.theme.LocalIsDarkTheme
import com.example.hello.ui.theme.UpcomingAlertBadgeTokens
import com.example.hello.ui.components.HelloIcons

@Composable
fun UpcomingFeedSection(
    alerts: List<UpcomingAlert>,
    onReminderDone: (String) -> Unit,
    onReminderSnooze: (String) -> Unit,
    onOpenContact: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHelloHaptics.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomizableIcon(
                    iconKey = HelloIconKey.BELL,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (alerts.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${alerts.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (alerts.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (alerts.isEmpty()) {
            UpcomingEmptyState(modifier = Modifier.padding(horizontal = 20.dp))
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(
                    items = alerts,
                    key = { it.id }
                ) { alert ->
                    UpcomingAlertCard(
                        alert = alert,
                        onDone = {
                            haptics.perform(SemanticHapticType.SUCCESS_CONFIRMATION)
                            onReminderDone(alert.id)
                        },
                        onSnooze = { onReminderSnooze(alert.id) },
                        onOpenContact = onOpenContact
                    )
                }
            }
        }
    }
}

private data class AlertVisualConfig(
    val icon: ImageVector,
    val iconContainerColor: Color,
    val iconContentColor: Color,
    val badgeText: String,
    val descriptionText: String
)

/**
 * Material 3 Expressive connected Upcoming Alert Card (ADR-0009):
 * - Surface color: surfaceContainer with 0dp elevation and zero borders
 * - Fixed uniform dimensions (260dp width, 156dp height) to avoid layout shifts in the carousel
 * - 40dp circular tonal icon container matching alert type
 * - Strict 1-line truncation on contact name and description
 * - Bottom-pinned action buttons row via flexible Spacer weight
 */
@Composable
fun UpcomingAlertCard(
    alert: UpcomingAlert,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onOpenContact: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val badgeTokens = UpcomingAlertBadgeTokens.forTheme(LocalIsDarkTheme.current)
    val config = when (alert) {
        is UpcomingAlert.BirthdayAlert -> {
            val bdayDesc = when {
                alert.turningAge != null && alert.note.isNotBlank() -> "Turning ${alert.turningAge} · ${alert.note}"
                alert.turningAge != null -> "Turning ${alert.turningAge}"
                alert.note.isNotBlank() -> alert.note
                else -> "Wish them well on their birthday"
            }
            AlertVisualConfig(
                icon = HelloIcons.Gift,
                iconContainerColor = badgeTokens.birthdayContainer,
                iconContentColor = badgeTokens.birthdayContent,
                badgeText = alert.dateText.ifBlank { "Birthday" },
                descriptionText = bdayDesc
            )
        }
        is UpcomingAlert.FollowUpReminder -> AlertVisualConfig(
            icon = HelloIcons.Bell,
            iconContainerColor = badgeTokens.followUpContainer,
            iconContentColor = badgeTokens.followUpContent,
            badgeText = alert.dueText.uppercase(),
            descriptionText = alert.taskDescription
        )
        is UpcomingAlert.SerendipityPrompt -> AlertVisualConfig(
            icon = HelloIcons.Zap,
            iconContainerColor = badgeTokens.serendipityContainer,
            iconContentColor = badgeTokens.serendipityContent,
            badgeText = "Say hi",
            descriptionText = alert.contextText
        )
    }

    val targetContactId = when (alert) {
        is UpcomingAlert.BirthdayAlert -> alert.contactId
        is UpcomingAlert.FollowUpReminder -> alert.contactId
        is UpcomingAlert.SerendipityPrompt -> alert.contactId
    }
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .width(260.dp)
            .height(156.dp)
            .clip(cardShape)
            .then(
                if (targetContactId.isNotBlank()) {
                    Modifier.clickable { onOpenContact(targetContactId) }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Header Row: 40dp Tonal Icon + Contact Name & Badge Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = config.iconContainerColor,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = config.icon,
                            contentDescription = null,
                            tint = config.iconContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = alert.contactName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = config.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body: Context / Task Description strictly 1 line
            Text(
                text = config.descriptionText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Pinned to bottom: Actions Row
            Spacer(modifier = Modifier.weight(1f))

            when (alert) {
                is UpcomingAlert.BirthdayAlert -> {
                    val snoozeInteraction = remember { MutableInteractionSource() }
                    val wishInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onSnooze,
                            interactionSource = snoozeInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.tactilePressScale(snoozeInteraction)
                        ) {
                            Icon(HelloIcons.Clock, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Snooze", style = MaterialTheme.typography.labelSmall)
                        }

                        FilledTonalButton(
                            onClick = onDone,
                            interactionSource = wishInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.tactilePressScale(wishInteraction)
                        ) {
                            Icon(HelloIcons.Check, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                is UpcomingAlert.FollowUpReminder -> {
                    val snoozeInteraction = remember { MutableInteractionSource() }
                    val doneInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onSnooze,
                            interactionSource = snoozeInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.tactilePressScale(snoozeInteraction)
                        ) {
                            Icon(HelloIcons.Clock, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Snooze", style = MaterialTheme.typography.labelSmall)
                        }

                        FilledTonalButton(
                            onClick = onDone,
                            interactionSource = doneInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.tactilePressScale(doneInteraction)
                        ) {
                            Icon(HelloIcons.Check, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                is UpcomingAlert.SerendipityPrompt -> {
                    val skipInteraction = remember { MutableInteractionSource() }
                    val viewInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onSnooze,
                            interactionSource = skipInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.tactilePressScale(skipInteraction)
                        ) {
                            Text("Skip", style = MaterialTheme.typography.labelSmall)
                        }

                        FilledTonalButton(
                            onClick = {
                                if (alert.contactId.isNotBlank()) {
                                    onOpenContact(alert.contactId)
                                } else {
                                    onDone()
                                }
                            },
                            interactionSource = viewInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.tactilePressScale(viewInteraction)
                        ) {
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpcomingEmptyState(
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmptyStateIllustration(
                drawableRes = R.drawable.ic_empty_upcoming,
                height = 76.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "All caught up! Take a breather",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "No upcoming reminders for the next 14 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
