package com.example.hello.ui.detail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.domain.model.Contact
import com.example.hello.domain.model.HelloIconKey
import com.example.hello.domain.model.Tag
import com.example.hello.ui.components.CustomizableIcon
import com.example.hello.ui.components.TagPillDefaults
import com.example.hello.ui.components.TonalTagPill
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.settings.shapeFor

private enum class ProfilePropertySection {
    PROPERTIES,
    TAGS,
    NOTES
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PropertiesPanel(
    contact: Contact?,
    allTags: List<Tag>,
    modifier: Modifier = Modifier,
    onCopiedValue: (String) -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHelloHaptics.current
    val tagIds = contact?.tagIds ?: emptyList()
    val matchingTags = allTags.filter { it.id in tagIds }
    val notes = contact?.notes.orEmpty()

    val hasExtendedProps = !contact?.role.isNullOrBlank() ||
        !contact?.company.isNullOrBlank() ||
        contact?.birthday != null ||
        !contact?.phone.isNullOrBlank() ||
        !contact?.email.isNullOrBlank() ||
        !contact?.customProperties.isNullOrEmpty()

    val visibleSections = buildList {
        if (hasExtendedProps) add(ProfilePropertySection.PROPERTIES)
        if (matchingTags.isNotEmpty()) add(ProfilePropertySection.TAGS)
        if (notes.isNotBlank()) add(ProfilePropertySection.NOTES)
    }

    if (visibleSections.isEmpty()) return

    // Connected M3 Expressive surface cards (24dp outer / 4dp inner seams, 2dp gap)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        visibleSections.forEachIndexed { index, section ->
            val cardShape = shapeFor(index, visibleSections.size)
            when (section) {
                ProfilePropertySection.PROPERTIES -> {
                    Surface(
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "PROPERTIES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!contact?.role.isNullOrBlank() || !contact?.company.isNullOrBlank()) {
                                    val roleCompany = listOfNotNull(
                                        contact?.role?.ifBlank { null },
                                        contact?.company?.ifBlank { null }
                                    ).joinToString(" at ")
                                    PropertyChip(iconKey = HelloIconKey.BRIEFCASE, label = roleCompany)
                                }
                                if (contact?.birthday != null) {
                                    val displayBday = com.example.hello.ui.components.BirthdayInputUtils.formatDisplayBirthday(contact.birthday)
                                    PropertyChip(iconKey = HelloIconKey.CAKE, label = displayBday)
                                }
                                if (!contact?.phone.isNullOrBlank()) {
                                    val phone = contact.phone
                                    PropertyChip(
                                        iconKey = HelloIconKey.PHONE,
                                        label = phone,
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(phone))
                                            haptics.perform(SemanticHapticType.THRESHOLD_ACTIVATION)
                                            onCopiedValue("Copied phone number")
                                        }
                                    )
                                }
                                if (!contact?.email.isNullOrBlank()) {
                                    val email = contact.email
                                    PropertyChip(
                                        iconKey = HelloIconKey.MAIL,
                                        label = email,
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(email))
                                            haptics.perform(SemanticHapticType.THRESHOLD_ACTIVATION)
                                            onCopiedValue("Copied email")
                                        }
                                    )
                                }
                                contact?.customProperties?.forEach { (key, value) ->
                                    if (value.isNotBlank()) {
                                        PropertyChip(iconKey = HelloIconKey.SPARKLES, label = "$key: $value")
                                    }
                                }
                            }
                        }
                    }
                }

                ProfilePropertySection.TAGS -> {
                    Surface(
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "TAGS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing),
                                verticalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing)
                            ) {
                                matchingTags.forEach { tag ->
                                    TonalTagPill(tag = tag)
                                }
                            }
                        }
                    }
                }

                ProfilePropertySection.NOTES -> {
                    Surface(
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "NOTES & CONTEXT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyChip(
    iconKey: HelloIconKey,
    label: String,
    onClick: (() -> Unit)? = null
) {
    val chipShape = RoundedCornerShape(12.dp)
    Surface(
        shape = chipShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .clip(chipShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomizableIcon(
                iconKey = iconKey,
                size = 14.dp,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
