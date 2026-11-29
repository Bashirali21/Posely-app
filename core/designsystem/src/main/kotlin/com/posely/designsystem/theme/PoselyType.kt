package com.posely.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Type scale. Display uses a heavy grotesque; hints use a handwritten face.
 * To use the brand fonts, drop Bricolage Grotesque and Caveat TTFs into
 * res/font and swap the two families below; nothing else changes.
 */
@Immutable
data class PoselyType(
    val display: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val hand: TextStyle,
)

private val DisplayFamily = FontFamily.Default
private val HandFamily = FontFamily.Cursive

internal val DefaultPoselyType = PoselyType(
    display = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-1.2).sp),
    title = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.5).sp),
    headline = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 24.sp),
    body = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    label = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp),
    caption = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
    hand = TextStyle(fontFamily = HandFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 24.sp),
)
