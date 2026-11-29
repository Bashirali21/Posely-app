package com.posely.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalPoselyColors = staticCompositionLocalOf { LightPoselyColors }
private val LocalPoselyType = staticCompositionLocalOf { DefaultPoselyType }

/**
 * Sticker Pop theme. Always light: the brand look is the same whatever the phone's
 * dark mode is set to.
 */
@Composable
fun PoselyTheme(content: @Composable () -> Unit) {
    val colors = LightPoselyColors
    val scheme = lightColorScheme(
        primary = colors.ink,
        onPrimary = colors.surface,
        background = colors.background,
        onBackground = colors.ink,
        surface = colors.surface,
        onSurface = colors.ink,
        error = colors.danger,
    )
    CompositionLocalProvider(
        LocalPoselyColors provides colors,
        LocalPoselyType provides DefaultPoselyType,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** Accessors for the Sticker Pop tokens. */
object Posely {
    val colors: PoselyColors
        @Composable @ReadOnlyComposable get() = LocalPoselyColors.current
    val type: PoselyType
        @Composable @ReadOnlyComposable get() = LocalPoselyType.current
}
