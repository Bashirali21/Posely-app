package com.posely.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Stroke icon set drawn on a 24-unit grid, matched to the sticker ink weight.
 * Material icon artifacts are not used, so the app ships only these vectors.
 */
object PoselyIcons {
    val Back: ImageVector = strokeIcon("Back", "M15 5L8 12L15 19", autoMirror = true)
    val Close: ImageVector = strokeIcon("Close", "M6 6L18 18M18 6L6 18")
    val Camera: ImageVector = strokeIcon(
        "Camera",
        "M4 8H7L9 5H15L17 8H20V19H4Z M15.5 13A3.5 3.5 0 1 1 8.5 13A3.5 3.5 0 1 1 15.5 13Z",
    )
    val Flip: ImageVector = strokeIcon(
        "Flip",
        "M4 12A8 8 0 0 1 18 7L20 9M20 12A8 8 0 0 1 6 17L4 15M20 4V9H15M4 20V15H9",
    )
    val Gallery: ImageVector = strokeIcon(
        "Gallery",
        "M7 4H17A3 3 0 0 1 20 7V17A3 3 0 0 1 17 20H7A3 3 0 0 1 4 17V7A3 3 0 0 1 7 4ZM4 16L9 11L13 15L16 12L20 16",
    )
    val Heart: ImageVector = strokeIcon(
        "Heart",
        "M12 20C12 20 5 15.5 5 10A4 4 0 0 1 12 7.4A4 4 0 0 1 19 10C19 15.5 12 20 12 20Z",
    )
    val HeartFilled: ImageVector = strokeIcon(
        "HeartFilled",
        "M12 20C12 20 5 15.5 5 10A4 4 0 0 1 12 7.4A4 4 0 0 1 19 10C19 15.5 12 20 12 20Z",
        filled = true,
    )
    val Crown: ImageVector = strokeIcon("Crown", "M4 19H20M5 16L4 7L9 11L12 5L15 11L20 7L19 16Z")
    val Play: ImageVector = strokeIcon("Play", "M8 5L19 12L8 19Z", filled = true)
    val Check: ImageVector = strokeIcon("Check", "M5 12.5L10 17.5L19 7")
    val Mirror: ImageVector = strokeIcon("Mirror", "M12 3V21M9 7L4 17H9ZM15 7L20 17H15Z")
    val Eye: ImageVector = strokeIcon(
        "Eye",
        "M2 12C2 12 5.5 5 12 5C18.5 5 22 12 22 12C22 12 18.5 19 12 19C5.5 19 2 12 2 12ZM15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12Z",
    )
    val Globe: ImageVector = strokeIcon(
        "Globe",
        "M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12ZM3 12H21M12 3C14.5 6 14.5 18 12 21M12 3C9.5 6 9.5 18 12 21",
    )
    val ChevronRight: ImageVector = strokeIcon("ChevronRight", "M9 5L16 12L9 19", autoMirror = true)
    val Settings: ImageVector = strokeIcon(
        "Settings",
        "M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12Z" +
            "M10.3 3.5H13.7L14.3 6A6.5 6.5 0 0 1 15.9 6.9L18.4 6.1L20.1 9L18.2 10.8A6.5 6.5 0 0 1 18.2 13.2L20.1 15L18.4 17.9" +
            "L15.9 17.1A6.5 6.5 0 0 1 14.3 18L13.7 20.5H10.3L9.7 18A6.5 6.5 0 0 1 8.1 17.1L5.6 17.9L3.9 15L5.8 13.2" +
            "A6.5 6.5 0 0 1 5.8 10.8L3.9 9L5.6 6.1L8.1 6.9A6.5 6.5 0 0 1 9.7 6Z",
    )
    val Share: ImageVector = strokeIcon("Share", "M12 15V3M7 8L12 3L17 8M5 12V19A2 2 0 0 0 7 21H17A2 2 0 0 0 19 19V12")
    val Trash: ImageVector = strokeIcon(
        "Trash",
        "M4 7H20M9 7V4.5H15V7M18 7L17.2 19.2A2 2 0 0 1 15.2 21H8.8A2 2 0 0 1 6.8 19.2L6 7M10 11V17M14 11V17",
    )
    private const val STAR = "M12 3.5L14.6 8.9L20.5 9.7L16.2 13.8L17.3 19.7L12 16.9L6.7 19.7L7.8 13.8L3.5 9.7L9.4 8.9Z"
    val Star: ImageVector = strokeIcon("Star", STAR)
    val StarFilled: ImageVector = strokeIcon("StarFilled", STAR, filled = true)
    val Mail: ImageVector = strokeIcon("Mail", "M4 6H20V18H4ZM4 7L12 13L20 7")
    val Shield: ImageVector = strokeIcon("Shield", "M12 3L19.5 6V11.5C19.5 16 16.3 19.4 12 21C7.7 19.4 4.5 16 4.5 11.5V6Z")
    val User: ImageVector = strokeIcon("User", "M16 8A4 4 0 1 1 8 8A4 4 0 1 1 16 8ZM4.5 20A7.5 7.5 0 0 1 19.5 20")

    /** [autoMirror] flips directional icons in right-to-left languages (Urdu, Arabic). */
    private fun strokeIcon(name: String, pathData: String, filled: Boolean = false, autoMirror: Boolean = false): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
