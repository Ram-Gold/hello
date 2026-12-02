package com.example.hello.ui.contacts.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.ui.components.HelloIcons
import com.example.hello.ui.components.LocalReducedMotion
import com.example.hello.ui.components.PullToActionState
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType

/**
 * Pure visual metrics for [PullToActionArchiveHeader].
 *
 * Keeps the Archive icon upright while rotating the directional arrow from
 * `0°` (down) to `180°` (up) across pull progress.
 */
data class PullToActionArchiveVisualState(
    val alpha: Float,
    val scale: Float,
    val arrowRotationDeg: Float,
    val label: String
)

fun computePullToActionArchiveVisualState(
    progress: Float,
    isTriggered: Boolean,
    isReducedMotion: Boolean = false
): PullToActionArchiveVisualState {
    val clampedProgress = progress.coerceIn(0f, 1f)
    return PullToActionArchiveVisualState(
        alpha = (progress * 1.5f).coerceIn(0f, 1f),
        scale = if (isReducedMotion) 1f else (0.75f + progress * 0.35f).coerceIn(0.75f, 1.15f),
        arrowRotationDeg = if (isReducedMotion) {
            if (isTriggered) 180f else 0f
        } else {
            clampedProgress * 180f
        },
        label = if (isTriggered) "Release for archive" else "Pull for archive"
    )
}

/**
 * Scroll-driven reveal header displayed above the contacts list during overscroll.
 *
 * Keeps the Archive icon upright while dynamically rotating a directional pull arrow
 * from down (`0°`) to up (`180°`) as pull progress approaches the release threshold.
 */
@Composable
fun PullToActionArchiveHeader(
    state: PullToActionState,
    modifier: Modifier = Modifier
) {
    if (state.pullOffsetPx <= 0f) return

    val density = LocalDensity.current
    val haptics = LocalHelloHaptics.current

    LaunchedEffect(state.isTriggered) {
        if (state.isTriggered) {
            haptics.perform(SemanticHapticType.THRESHOLD_ACTIVATION)
        }
    }

    val heightDp = with(density) { state.pullOffsetPx.toDp() }
    val isTriggered = state.isTriggered
    val isReducedMotion = LocalReducedMotion.current
    val visualState = computePullToActionArchiveVisualState(
        progress = state.progress,
        isTriggered = isTriggered,
        isReducedMotion = isReducedMotion
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val iconTint = if (isTriggered) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isTriggered) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier
                .graphicsLayer {
                    this.alpha = visualState.alpha
                    this.scaleX = visualState.scale
                    this.scaleY = visualState.scale
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = HelloIcons.Archive,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(18.dp)
                        .testTag("pull_archive_icon")
                )
                Spacer(modifier = Modifier.width(6.dp))
                AnimatedContent(
                    targetState = visualState.label,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "PullToActionLabel"
                ) { labelText ->
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = if (isTriggered) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = HelloIcons.ArrowDown,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag("pull_archive_arrow")
                        .graphicsLayer {
                            rotationZ = visualState.arrowRotationDeg
                        }
                )
            }
        }
    }
}

