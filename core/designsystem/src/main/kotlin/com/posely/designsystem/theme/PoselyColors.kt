package com.posely.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Sticker Pop palette. Sticker fills (yellow, pink, mint, orange) always carry
 * [onSticker] ink so contrast holds in light and dark.
 */
@Immutable
data class PoselyColors(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val outline: Color,
    val shadow: Color,
    val onSticker: Color,
    val yellow: Color,
    val pink: Color,
    val mint: Color,
    val orange: Color,
    val lilac: Color,
    val danger: Color,
)

internal val LightPoselyColors = PoselyColors(
    background = Color(0xFFE9E3FF),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF121212),
    inkMuted = Color(0xFF4A4458),
    outline = Color(0xFF121212),
    shadow = Color(0xFF121212),
    onSticker = Color(0xFF121212),
    yellow = Color(0xFFFFD23F),
    pink = Color(0xFFFF9EC7),
    mint = Color(0xFF8EE3C8),
    orange = Color(0xFFFF8A5B),
    lilac = Color(0xFFC9BCFF),
    danger = Color(0xFFB3261E),
)

/** Parses a `#RRGGBB` category colour from pose data, falling back to yellow. */
fun stickerColorOf(hex: String?, fallback: Color): Color {
    if (hex == null || hex.length != 7 || !hex.startsWith("#")) return fallback
    val value = hex.substring(1).toLongOrNull(16) ?: return fallback
    return Color(0xFF000000 or value)
}
