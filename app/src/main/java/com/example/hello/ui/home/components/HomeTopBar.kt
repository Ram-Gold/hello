package com.example.hello.ui.home.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.ui.theme.AmbientHeaderPhase
import com.example.hello.ui.theme.AmbientHeaderWashTokens
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.theme.LocalIsDarkTheme
import com.example.hello.ui.components.HelloIcons

@Composable
fun HomeTopBar(
    userName: String,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    ambientHeaderPhase: AmbientHeaderPhase = AmbientHeaderPhase.DAY,
    greetingHour: Int = HomeGreetingFormatter.currentLocalHour()
) {
    val settingsButtonContainer = AmbientHeaderWashTokens
        .forPhaseAndTheme(ambientHeaderPhase, LocalIsDarkTheme.current)
        .settingsButtonContainer
    val stackedGreeting = HomeGreetingFormatter.resolveStackedGreeting(
        hour = greetingHour,
        userName = userName
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Editorial Stacked time-of-day greeting (never truncates long names)
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (stackedGreeting.nameLine != null) {
                Text(
                    text = stackedGreeting.greetingLine,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stackedGreeting.nameLine,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = stackedGreeting.greetingLine,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Right: Settings button (48dp minimum touch target, 42dp visual translucent circle over Ambient Header Wash)
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.size(48.dp)
        ) {
            androidx.compose.foundation.layout.Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(settingsButtonContainer)
            ) {
                Icon(
                    imageVector = HelloIcons.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Preview(name = "HomeTopBar Evening Light", showBackground = true)
@Composable
fun HomeTopBarLightPreview() {
    HelloTheme(darkTheme = false) {
        HomeTopBar(
            userName = "Ram",
            ambientHeaderPhase = AmbientHeaderPhase.DUSK,
            greetingHour = 18,
            onSettingsClick = {}
        )
    }
}

@Preview(name = "HomeTopBar Evening Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun HomeTopBarDarkPreview() {
    HelloTheme(darkTheme = true) {
        HomeTopBar(
            userName = "Ram",
            ambientHeaderPhase = AmbientHeaderPhase.NIGHT,
            greetingHour = 21,
            onSettingsClick = {}
        )
    }
}

@Preview(name = "HomeTopBar Blank Name", showBackground = true)
@Composable
fun HomeTopBarBlankNamePreview() {
    HelloTheme(darkTheme = false) {
        HomeTopBar(
            userName = "",
            ambientHeaderPhase = AmbientHeaderPhase.DAY,
            greetingHour = 14,
            onSettingsClick = {}
        )
    }
}
