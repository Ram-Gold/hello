package com.example.hello.ui.theme

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypographyTest {

    @Test
    fun mallowFontFamily_isConfigured() {
        assertNotNull(MallowFontFamily)
    }

    @Test
    fun vellumFontFamily_isConfigured() {
        assertNotNull(VellumFontFamily)
    }

    @Test
    fun allDesignHeaderAndTitleStyles_useMallow() {
        val headerStyles = listOf(
            "displayLarge" to DesignTypography.displayLarge,
            "displayMedium" to DesignTypography.displayMedium,
            "displaySmall" to DesignTypography.displaySmall,
            "headlineLarge" to DesignTypography.headlineLarge,
            "headlineMedium" to DesignTypography.headlineMedium,
            "headlineSmall" to DesignTypography.headlineSmall,
            "titleLarge" to DesignTypography.titleLarge,
            "titleMedium" to DesignTypography.titleMedium,
            "titleSmall" to DesignTypography.titleSmall
        )

        for ((name, style) in headerStyles) {
            assertEquals("Design header style '$name' should use Mallow font", MallowFontFamily, style.fontFamily)
            assertNotNull("Design header style '$name' should have explicit fontWeight", style.fontWeight)
            assertTrue(
                "Design header style '$name' should be Medium (500) or SemiBold (600), found: ${style.fontWeight}",
                style.fontWeight in listOf(FontWeight.Medium, FontWeight.SemiBold)
            )
        }
    }

    @Test
    fun allDesignBodyAndLabelStyles_useVellum() {
        val textStyles = listOf(
            "bodyLarge" to DesignTypography.bodyLarge,
            "bodyMedium" to DesignTypography.bodyMedium,
            "bodySmall" to DesignTypography.bodySmall,
            "labelLarge" to DesignTypography.labelLarge,
            "labelMedium" to DesignTypography.labelMedium,
            "labelSmall" to DesignTypography.labelSmall
        )

        for ((name, style) in textStyles) {
            assertEquals("Design text style '$name' should use Vellum font", VellumFontFamily, style.fontFamily)
            assertNotNull("Design text style '$name' should have explicit fontWeight", style.fontWeight)
            assertTrue(
                "Design text style '$name' should be Normal (400) or Medium (500), found: ${style.fontWeight}",
                style.fontWeight in listOf(FontWeight.Normal, FontWeight.Medium)
            )
        }
    }

    @Test
    fun allDesignFifteenTypographyFormats_areProperlyDefined() {
        val allStyles = listOf(
            DesignTypography.displayLarge,
            DesignTypography.displayMedium,
            DesignTypography.displaySmall,
            DesignTypography.headlineLarge,
            DesignTypography.headlineMedium,
            DesignTypography.headlineSmall,
            DesignTypography.titleLarge,
            DesignTypography.titleMedium,
            DesignTypography.titleSmall,
            DesignTypography.bodyLarge,
            DesignTypography.bodyMedium,
            DesignTypography.bodySmall,
            DesignTypography.labelLarge,
            DesignTypography.labelMedium,
            DesignTypography.labelSmall
        )

        assertEquals(15, allStyles.size)
        for (style in allStyles) {
            assertTrue("Font size should be > 0.sp", style.fontSize.value > 0f)
            assertTrue("Line height should be > 0.sp", style.lineHeight.value > 0f)
            assertTrue(
                "Font family must be either Mallow or Vellum",
                style.fontFamily == MallowFontFamily || style.fontFamily == VellumFontFamily
            )
            assertTrue(
                "Synthesized FontWeight.Bold (700+) is prohibited by DESIGN.md",
                (style.fontWeight?.weight ?: 400) <= FontWeight.SemiBold.weight
            )
        }
    }

    @Test
    fun designTypographicScale_matchesDesignSpec() {
        assertTrue("Hero size in 48..64", DesignTypography.displayLarge.fontSize.value in 48f..64f)
        assertEquals(36f, DesignTypography.headlineLarge.fontSize.value, 0.01f)
        assertEquals(28f, DesignTypography.headlineMedium.fontSize.value, 0.01f)
        assertEquals(22f, DesignTypography.headlineSmall.fontSize.value, 0.01f)
        assertEquals(22f, DesignTypography.titleLarge.fontSize.value, 0.01f)
        assertEquals(16f, DesignTypography.bodyLarge.fontSize.value, 0.01f)
        assertEquals(13f, DesignTypography.bodySmall.fontSize.value, 0.01f)
        assertEquals(13f, DesignTypography.labelSmall.fontSize.value, 0.01f)
    }
}
