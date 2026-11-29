package com.posely.feature.camera.presentation.camera.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.theme.Posely

/** Range of the guide size, shared by the Size slider and the pinch gesture. */
internal val GuideScaleRange = 0.4f..2.5f

/** Range of the guide strength (line and hint opacity). */
internal val GuideStrengthRange = 0.2f..1f

/** The guide's two dials on one white sticker: how strong it is and how big it is. */
@Composable
internal fun GuideControls(
    strength: Float,
    onStrengthChange: (Float) -> Unit,
    scale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    StickerCard(
        modifier = modifier.fillMaxWidth(),
        color = Posely.colors.surface,
        shadowOffset = 0.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Column {
            GuideSliderRow(
                label = stringResource(R.string.camera_guide),
                value = strength,
                onValueChange = onStrengthChange,
                valueRange = GuideStrengthRange,
            )
            GuideSliderRow(
                label = stringResource(R.string.camera_size),
                value = scale,
                onValueChange = onScaleChange,
                valueRange = GuideScaleRange,
            )
        }
    }
}

@Composable
private fun GuideSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
) {
    val colors = Posely.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Same label width on both rows so the two tracks line up.
        Text(label, style = Posely.type.label, color = colors.ink, modifier = Modifier.widthIn(min = 52.dp))
        Slider(
            value = value.coerceIn(valueRange),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = colors.ink,
                activeTrackColor = colors.ink,
                inactiveTrackColor = colors.lilac,
            ),
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
        )
    }
}
