package com.example.hello.ui.theme

import androidx.compose.ui.graphics.Color
import java.time.LocalTime

// Avatar Pastel Tint Palette (Warm & Playful)
val AvatarPeach = Color(0xFFFFDDD2)
val AvatarAmber = Color(0xFFFFE8D6)
val AvatarSage = Color(0xFFD8E2DC)
val AvatarSky = Color(0xFFE8F1F5)
val AvatarRose = Color(0xFFFFCAD4)
val AvatarLavender = Color(0xFFE2D4F0)

// Minimalist Monochrome Palette (Fontpair Design System - .agents/design.md)
val PaletteBackground = Color(0xFFFFFFFF)
val PaletteForeground = Color(0xFF161616)
val PaletteForegroundMuted = Color(0xFF3A3A3A)
val PalettePrimary = Color(0xFF121212)
val PaletteAccent = Color(0xFF404040)
val PaletteBorder = Color(0xFFE2E8F0)

// Minimalist Monochrome Dark Mode Palette
val DarkPaletteBackground = Color(0xFF121212)
val DarkPaletteSurface = Color(0xFF1A1A1A)
val DarkPaletteSurfaceVariant = Color(0xFF242424)
val DarkPaletteForeground = Color(0xFFF8FAFC)
val DarkPaletteForegroundMuted = Color(0xFFA1A1AA)
val DarkPalettePrimary = Color(0xFFFFFFFF)
val DarkPalettePrimaryOn = Color(0xFF121212)
val DarkPaletteAccent = Color(0xFF71717A)
val DarkPaletteBorder = Color(0xFF2E2E2E)

/**
 * Time-of-day phases for the Home Tab Ambient Header Wash (ADR-0042).
 * Evaluated once from the local device clock on app open (zero location/network calls).
 */
enum class AmbientHeaderPhase {
    DAY,
    DUSK,
    NIGHT;

    companion object {
        fun fromHour(hour: Int): AmbientHeaderPhase {
            val normalized = ((hour % 24) + 24) % 24
            return when (normalized) {
                in 6..16 -> DAY
                in 17..19 -> DUSK
                else -> NIGHT
            }
        }

        fun fromCurrentLocalTime(): AmbientHeaderPhase = fromHour(LocalTime.now().hour)
    }
}

/**
 * Ambient Header Wash color tokens for the Home Tab (ADR-0042).
 * Time of day selects the hue (Day warm orange, Dusk blended peach-indigo, Night twilight blue);
 * Theme Mode selects luminance (airy wash in Light Mode, deep ambient glow in Dark Mode).
 */
data class AmbientHeaderWashPalette(
    val baseTopTint: Color,
    val primaryBloom: Color,
    val secondaryBloom: Color,
    val accentBloom: Color,
    val settingsButtonContainer: Color
)

object AmbientHeaderWashTokens {
    private val LightSettingsContainer = Color(0xADFFFFFF)
    private val DarkSettingsContainer = Color(0x1AFFFFFF)

    val DayLight = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFFFDF2E6),
        primaryBloom = Color(0xE6FDD6B2),
        secondaryBloom = Color(0xC7FFCEC6),
        accentBloom = Color(0x9EFDECC8),
        settingsButtonContainer = LightSettingsContainer
    )

    val DayDark = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFF211814),
        primaryBloom = Color(0x8C7A4426),
        secondaryBloom = Color(0x6B72302E),
        accentBloom = Color(0x576B4C22),
        settingsButtonContainer = DarkSettingsContainer
    )

    val DuskLight = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFFF7EFF5),
        primaryBloom = Color(0xD6F9C9A8),
        secondaryBloom = Color(0xCCCFC4EC),
        accentBloom = Color(0xA3F6C6CE),
        settingsButtonContainer = LightSettingsContainer
    )

    val DuskDark = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFF1D1824),
        primaryBloom = Color(0x807A4230),
        secondaryBloom = Color(0x8A46356B),
        accentBloom = Color(0x615D334A),
        settingsButtonContainer = DarkSettingsContainer
    )

    val NightLight = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFFEDF4FA),
        primaryBloom = Color(0xE0B9DAF0),
        secondaryBloom = Color(0xC7C9C4EA),
        accentBloom = Color(0x99D3E5EF),
        settingsButtonContainer = LightSettingsContainer
    )

    val NightDark = AmbientHeaderWashPalette(
        baseTopTint = Color(0xFF131B24),
        primaryBloom = Color(0x94204B6E),
        secondaryBloom = Color(0x80393066),
        accentBloom = Color(0x611E3A52),
        settingsButtonContainer = DarkSettingsContainer
    )

    fun forPhaseAndTheme(phase: AmbientHeaderPhase, isDark: Boolean): AmbientHeaderWashPalette =
        when (phase) {
            AmbientHeaderPhase.DAY -> if (isDark) DayDark else DayLight
            AmbientHeaderPhase.DUSK -> if (isDark) DuskDark else DuskLight
            AmbientHeaderPhase.NIGHT -> if (isDark) NightDark else NightLight
        }
}

/**
 * Crisp 40dp semantic icon badge tokens for Upcoming Alert Cards (ADR-0042).
 * Card backgrounds remain neutral monochrome `surfaceContainer`.
 */
data class UpcomingAlertBadgePalette(
    val birthdayContainer: Color,
    val birthdayContent: Color,
    val followUpContainer: Color,
    val followUpContent: Color,
    val serendipityContainer: Color,
    val serendipityContent: Color
)

object UpcomingAlertBadgeTokens {
    val Light = UpcomingAlertBadgePalette(
        birthdayContainer = Color(0xFFF5D5BC),
        birthdayContent = Color(0xFF8F4B24),
        followUpContainer = Color(0xFFC1DCEC),
        followUpContent = Color(0xFF245573),
        serendipityContainer = Color(0xFFDACAE8),
        serendipityContent = Color(0xFF5A3973)
    )

    val Dark = UpcomingAlertBadgePalette(
        birthdayContainer = Color(0xFF493324),
        birthdayContent = Color(0xFFF2BA8E),
        followUpContainer = Color(0xFF274052),
        followUpContent = Color(0xFF93C6E4),
        serendipityContainer = Color(0xFF3F304D),
        serendipityContent = Color(0xFFCCAEE2)
    )

    fun forTheme(isDark: Boolean): UpcomingAlertBadgePalette = if (isDark) Dark else Light
}
