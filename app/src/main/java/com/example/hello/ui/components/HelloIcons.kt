package com.example.hello.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Canonical Feather Icons vector library for Hello (per .agents/DESIGN.md).
 *
 * Every vector uses a 24x24 viewport with crisp 2dp round-cap/round-join editorial strokes.
 * Active navigation and favorite icons also provide matched filled Feather silhouettes
 * so active vs. inactive states remain unmistakably distinct.
 */
object HelloIcons {

    private val strokeBrush = SolidColor(Color.Black)

    private fun feather(
        name: String,
        vararg pathData: String
    ): ImageVector = feather(name = name, autoMirror = false, pathData = pathData)

    private fun feather(
        name: String,
        autoMirror: Boolean,
        vararg pathData: String
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = "HelloIcons.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        )
        for (d in pathData) {
            builder.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    private fun featherFilled(
        name: String,
        filledPaths: List<String>,
        strokePaths: List<String> = emptyList(),
        fillType: PathFillType = PathFillType.NonZero
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = "HelloIcons.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (d in filledPaths) {
            builder.addPath(
                pathData = addPathNodes(d),
                pathFillType = fillType,
                fill = strokeBrush,
                stroke = strokeBrush,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        for (d in strokePaths) {
            builder.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = strokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    // --- Navigation & Directional ---

    val ArrowLeft: ImageVector by lazy {
        feather(
            name = "ArrowLeft",
            autoMirror = true,
            "M19 12H5",
            "M12 19l-7-7 7-7"
        )
    }

    val ArrowRight: ImageVector by lazy {
        feather(
            name = "ArrowRight",
            autoMirror = true,
            "M5 12h14",
            "M12 5l7 7-7 7"
        )
    }

    val ArrowUp: ImageVector by lazy {
        feather(
            name = "ArrowUp",
            "M12 19V5",
            "M5 12l7-7 7 7"
        )
    }

    val ArrowDown: ImageVector by lazy {
        feather(
            name = "ArrowDown",
            "M12 5v14",
            "M19 12l-7 7-7-7"
        )
    }

    val ChevronLeft: ImageVector by lazy {
        feather(
            name = "ChevronLeft",
            autoMirror = true,
            "M15 18l-6-6 6-6"
        )
    }

    val ChevronRight: ImageVector by lazy {
        feather(
            name = "ChevronRight",
            autoMirror = true,
            "M9 18l6-6-6-6"
        )
    }

    val ChevronDown: ImageVector by lazy {
        feather(
            name = "ChevronDown",
            "M6 9l6 6 6-6"
        )
    }

    val ChevronsUpDown: ImageVector by lazy {
        feather(
            name = "ChevronsUpDown",
            "M7 15l5 5 5-5",
            "M7 9l5-5 5 5"
        )
    }

    // --- Primary Navigation Tabs (Outlined & Filled) ---

    val Home: ImageVector by lazy {
        feather(
            name = "Home",
            "M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            "M9 22V12h6v10"
        )
    }

    val HomeFilled: ImageVector by lazy {
        featherFilled(
            name = "HomeFilled",
            filledPaths = listOf(
                // Outer house silhouette minus centered doorway cutout
                "M3 9l9-7 9 7v11a2 2 0 0 1-2 2h-4v-8H9v8H5a2 2 0 0 1-2-2z"
            )
        )
    }

    val Users: ImageVector by lazy {
        feather(
            name = "Users",
            "M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2",
            "M9 3a4 4 0 1 0 0 8 4 4 0 1 0 0-8z",
            "M23 21v-2a4 4 0 0 0-3-3.87",
            "M16 3.13a4 4 0 0 1 0 7.75"
        )
    }

    val UsersFilled: ImageVector by lazy {
        featherFilled(
            name = "UsersFilled",
            filledPaths = listOf(
                "M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2z",
                "M9 3a4 4 0 1 0 0 8 4 4 0 1 0 0-8z"
            ),
            strokePaths = listOf(
                "M23 21v-2a4 4 0 0 0-3-3.87",
                "M16 3.13a4 4 0 0 1 0 7.75"
            )
        )
    }

    val Calendar: ImageVector by lazy {
        feather(
            name = "Calendar",
            "M19 4H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2z",
            "M16 2v4",
            "M8 2v4",
            "M3 10h18"
        )
    }

    val CalendarFilled: ImageVector by lazy {
        featherFilled(
            name = "CalendarFilled",
            filledPaths = listOf(
                "M19 4H5a2 2 0 0 0-2 2v4h18V6a2 2 0 0 0-2-2z"
            ),
            strokePaths = listOf(
                "M19 4H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2z",
                "M16 2v4",
                "M8 2v4",
                "M8 14h2",
                "M14 14h2",
                "M8 18h2"
            )
        )
    }

    // --- Core Actions & Controls ---

    val Plus: ImageVector by lazy {
        feather(
            name = "Plus",
            "M12 5v14",
            "M5 12h14"
        )
    }

    val Check: ImageVector by lazy {
        feather(
            name = "Check",
            "M20 6L9 17l-5-5"
        )
    }

    val CheckCircle: ImageVector by lazy {
        feather(
            name = "CheckCircle",
            "M22 11.08V12a10 10 0 1 1-5.93-9.14",
            "M22 4L12 14.01l-3-3"
        )
    }

    val CheckSquare: ImageVector by lazy {
        feather(
            name = "CheckSquare",
            "M9 11l3 3L22 4",
            "M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"
        )
    }

    val X: ImageVector by lazy {
        feather(
            name = "X",
            "M18 6L6 18",
            "M6 6l12 12"
        )
    }

    val Search: ImageVector by lazy {
        feather(
            name = "Search",
            "M11 3a8 8 0 1 0 0 16 8 8 0 1 0 0-16z",
            "M21 21l-4.35-4.35"
        )
    }

    val Settings: ImageVector by lazy {
        feather(
            name = "Settings",
            "M12 9a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"
        )
    }

    val Edit2: ImageVector by lazy {
        feather(
            name = "Edit2",
            "M17 3a2.828 2.828 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5L17 3z"
        )
    }

    val Edit: ImageVector by lazy {
        feather(
            name = "Edit",
            "M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7",
            "M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"
        )
    }

    val Trash2: ImageVector by lazy {
        feather(
            name = "Trash2",
            "M3 6h18",
            "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
            "M10 11v6",
            "M14 11v6"
        )
    }

    val Archive: ImageVector by lazy {
        feather(
            name = "Archive",
            "M21 8v13H3V8",
            "M1 3h22v5H1z",
            "M10 12h4"
        )
    }

    val MoreVertical: ImageVector by lazy {
        featherFilled(
            name = "MoreVertical",
            filledPaths = listOf(
                "M12 4a1 1 0 1 0 0 2 1 1 0 1 0 0-2z",
                "M12 11a1 1 0 1 0 0 2 1 1 0 1 0 0-2z",
                "M12 18a1 1 0 1 0 0 2 1 1 0 1 0 0-2z"
            )
        )
    }

    val Share2: ImageVector by lazy {
        feather(
            name = "Share2",
            "M18 2a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M6 9a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M18 16a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M8.59 13.51l6.83 3.98",
            "M15.41 6.51l-6.82 3.98"
        )
    }

    val Filter: ImageVector by lazy {
        feather(
            name = "Filter",
            "M22 3H2l8 9.46V19l4 2v-8.54L22 3z"
        )
    }

    val Sliders: ImageVector by lazy {
        feather(
            name = "Sliders",
            "M4 21v-7",
            "M4 10V3",
            "M12 21v-9",
            "M12 8V3",
            "M20 21v-5",
            "M20 12V3",
            "M1 14h6",
            "M9 8h6",
            "M17 16h6"
        )
    }

    val RefreshCw: ImageVector by lazy {
        feather(
            name = "RefreshCw",
            "M23 4v6h-6",
            "M1 20v-6h6",
            "M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"
        )
    }

    val RotateCcw: ImageVector by lazy {
        feather(
            name = "RotateCcw",
            "M1 4v6h6",
            "M3.51 15a9 9 0 1 0 2.13-9.36L1 10"
        )
    }

    val Shuffle: ImageVector by lazy {
        feather(
            name = "Shuffle",
            "M16 3h5v5",
            "M4 20L21 3",
            "M21 16v5h-5",
            "M15 15l6 6",
            "M4 4l5 5"
        )
    }

    val Download: ImageVector by lazy {
        feather(
            name = "Download",
            "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
            "M7 10l5 5 5-5",
            "M12 15V3"
        )
    }

    // --- Contacts, Identity & Details ---

    val User: ImageVector by lazy {
        feather(
            name = "User",
            "M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2",
            "M12 3a4 4 0 1 0 0 8 4 4 0 1 0 0-8z"
        )
    }

    val UserPlus: ImageVector by lazy {
        feather(
            name = "UserPlus",
            "M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2",
            "M8.5 3a4 4 0 1 0 0 8 4 4 0 1 0 0-8z",
            "M20 8v6",
            "M23 11h-6"
        )
    }

    val Gift: ImageVector by lazy {
        feather(
            name = "Gift",
            "M20 12v10H4V12",
            "M2 7h20v5H2z",
            "M12 22V7",
            "M12 7H7.5a2.5 2.5 0 0 1 0-5C11 2 12 7 12 7z",
            "M12 7h4.5a2.5 2.5 0 0 0 0-5C13 2 12 7 12 7z"
        )
    }

    val Briefcase: ImageVector by lazy {
        feather(
            name = "Briefcase",
            "M4 7h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z",
            "M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"
        )
    }

    val Building: ImageVector by lazy {
        feather(
            name = "Building",
            "M4 21h16",
            "M6 21V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v16",
            "M9 7h2",
            "M13 7h2",
            "M9 11h2",
            "M13 11h2",
            "M10 21v-5h4v5"
        )
    }

    val Phone: ImageVector by lazy {
        feather(
            name = "Phone",
            "M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"
        )
    }

    val Mail: ImageVector by lazy {
        feather(
            name = "Mail",
            "M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z",
            "M22 6l-10 7L2 6"
        )
    }

    val MapPin: ImageVector by lazy {
        feather(
            name = "MapPin",
            "M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z",
            "M12 7a3 3 0 1 0 0 6 3 3 0 1 0 0-6z"
        )
    }

    val Camera: ImageVector by lazy {
        feather(
            name = "Camera",
            "M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z",
            "M12 9a4 4 0 1 0 0 8 4 4 0 1 0 0-8z"
        )
    }

    val Smile: ImageVector by lazy {
        feather(
            name = "Smile",
            "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
            "M8 14s1.5 2 4 2 4-2 4-2",
            "M9 9h.01",
            "M15 9h.01"
        )
    }

    val Star: ImageVector by lazy {
        feather(
            name = "Star",
            "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"
        )
    }

    val StarFilled: ImageVector by lazy {
        featherFilled(
            name = "StarFilled",
            filledPaths = listOf(
                "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"
            )
        )
    }

    // --- Time, Alerts & Notifications ---

    val Clock: ImageVector by lazy {
        feather(
            name = "Clock",
            "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
            "M12 6v6l4 2"
        )
    }

    val Bell: ImageVector by lazy {
        feather(
            name = "Bell",
            "M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9",
            "M13.73 21a2 2 0 0 1-3.46 0"
        )
    }

    val BellRing: ImageVector by lazy {
        feather(
            name = "BellRing",
            "M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9",
            "M13.73 21a2 2 0 0 1-3.46 0",
            "M21.5 7.5a9.5 9.5 0 0 0-2.1-4.6",
            "M4.6 2.9a9.5 9.5 0 0 0-2.1 4.6"
        )
    }

    val BellOff: ImageVector by lazy {
        feather(
            name = "BellOff",
            "M13.73 21a2 2 0 0 1-3.46 0",
            "M18.63 13A17.89 17.89 0 0 1 18 8",
            "M6.26 6.26A5.86 5.86 0 0 0 6 8c0 7-3 9-3 9h14",
            "M18 8a6 6 0 0 0-9.33-5",
            "M1 1l22 22"
        )
    }

    // --- Tags, Settings, System & Status ---

    val Tag: ImageVector by lazy {
        feather(
            name = "Tag",
            "M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z",
            "M7 7h.01"
        )
    }

    val GitMerge: ImageVector by lazy {
        feather(
            name = "GitMerge",
            "M18 15a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M6 3a3 3 0 1 0 0 6 3 3 0 1 0 0-6z",
            "M6 21V9a9 9 0 0 0 9 9"
        )
    }

    val Zap: ImageVector by lazy {
        feather(
            name = "Zap",
            "M13 2L3 14h9l-1 8 10-12h-9l1-8z"
        )
    }

    val Droplet: ImageVector by lazy {
        feather(
            name = "Droplet",
            "M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z"
        )
    }

    val Database: ImageVector by lazy {
        feather(
            name = "Database",
            "M12 2c4.97 0 9 1.34 9 3s-4.03 3-9 3-9-1.34-9-3 4.03-3 9-3z",
            "M21 12c0 1.66-4 3-9 3s-9-1.34-9-3",
            "M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5"
        )
    }

    val Info: ImageVector by lazy {
        feather(
            name = "Info",
            "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
            "M12 16v-4",
            "M12 8h.01"
        )
    }

    val Lock: ImageVector by lazy {
        feather(
            name = "Lock",
            "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z",
            "M7 11V7a5 5 0 0 1 10 0v4"
        )
    }

    val Shield: ImageVector by lazy {
        feather(
            name = "Shield",
            "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"
        )
    }

    val FileText: ImageVector by lazy {
        feather(
            name = "FileText",
            "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z",
            "M14 2v6h6",
            "M16 13H8",
            "M16 17H8",
            "M10 9H8"
        )
    }

    val Slash: ImageVector by lazy {
        feather(
            name = "Slash",
            "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
            "M4.93 4.93l14.14 14.14"
        )
    }

    val AlertCircle: ImageVector by lazy {
        feather(
            name = "AlertCircle",
            "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20z",
            "M12 8v4",
            "M12 16h.01"
        )
    }

    val WifiOff: ImageVector by lazy {
        feather(
            name = "WifiOff",
            "M1 1l22 22",
            "M16.72 11.06A10.94 10.94 0 0 1 19 12.55",
            "M5 12.55a10.94 10.94 0 0 1 5.17-2.39",
            "M10.71 5.05A16 16 0 0 1 22.58 9",
            "M1.42 9a15.91 15.91 0 0 1 4.7-2.88",
            "M8.53 16.11a6 6 0 0 1 6.95 0",
            "M12 20h.01"
        )
    }

    val Smartphone: ImageVector by lazy {
        feather(
            name = "Smartphone",
            "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z",
            "M12 18h.01"
        )
    }

    val all: List<ImageVector> by lazy {
        listOf(
            ArrowLeft, ArrowRight, ArrowUp, ArrowDown,
            ChevronLeft, ChevronRight, ChevronDown, ChevronsUpDown,
            Home, HomeFilled, Users, UsersFilled, Calendar, CalendarFilled,
            Plus, Check, CheckCircle, CheckSquare, X, Search, Settings,
            Edit2, Edit, Trash2, Archive, MoreVertical, Share2, Filter,
            Sliders, RefreshCw, RotateCcw, Shuffle, Download,
            User, UserPlus, Gift, Briefcase, Building, Phone, Mail,
            MapPin, Camera, Smile, Star, StarFilled,
            Clock, Bell, BellRing, BellOff,
            Tag, GitMerge, Zap, Droplet, Database, Info, Lock, Shield,
            FileText, Slash, AlertCircle, WifiOff, Smartphone
        )
    }
}
