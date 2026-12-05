package com.example.hello.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HelloIconsTest {

    @Test
    fun allFeatherVectors_haveCanonical24ViewportAndUniqueNames() {
        val icons = HelloIcons.all
        assertTrue("HelloIcons must expose Feather vectors", icons.isNotEmpty())

        val names = mutableSetOf<String>()
        for (icon in icons) {
            assertEquals("Viewport width for ${icon.name}", 24f, icon.viewportWidth, 0.001f)
            assertEquals("Viewport height for ${icon.name}", 24f, icon.viewportHeight, 0.001f)
            assertTrue("Vector ${icon.name} must contain at least one path", icon.root.size > 0)
            assertTrue("Duplicate icon name: ${icon.name}", names.add(icon.name))
        }
    }

    @Test
    fun activeTabAndFavoriteVariants_areDistinctFromOutlinedVariants() {
        assertNotEquals(HelloIcons.Home, HelloIcons.HomeFilled)
        assertNotEquals(HelloIcons.Users, HelloIcons.UsersFilled)
        assertNotEquals(HelloIcons.Calendar, HelloIcons.CalendarFilled)
        assertNotEquals(HelloIcons.Star, HelloIcons.StarFilled)
    }

    @Test
    fun productionUiSources_doNotImportMaterialIcons() {
        val uiRoot = File("src/main/java/com/example/hello/ui")
            .takeIf { it.exists() }
            ?: File("app/src/main/java/com/example/hello/ui")
        assertTrue("UI source directory must exist", uiRoot.exists())

        val offenders = uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("androidx.compose.material.icons.") }
            .map { it.relativeTo(uiRoot).path }
            .toList()

        assertFalse(
            "Production UI files must use Feather HelloIcons exclusively, found Material Icons in: $offenders",
            offenders.isNotEmpty()
        )
    }
}
