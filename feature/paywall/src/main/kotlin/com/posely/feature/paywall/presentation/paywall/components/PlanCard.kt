package com.posely.feature.paywall.presentation.paywall.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.posely.data.monetization.domain.model.PlanPeriod
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerCard
import com.posely.designsystem.component.StickerTag
import com.posely.designsystem.theme.Posely
import com.posely.feature.paywall.presentation.paywall.model.PlanUiModel

/** One subscription plan; selected turns yellow, best value carries a pink tag. */
@Composable
internal fun PlanCard(plan: PlanUiModel, selected: Boolean, onClick: () -> Unit) {
    val colors = Posely.colors
    StickerCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
        color = if (selected) colors.yellow else colors.surface,
        rotation = if (selected) -1f else 0f,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(plan.price, style = Posely.type.title, color = if (selected) colors.onSticker else colors.ink)
                Text(
                    stringResource(
                        when (plan.period) {
                            PlanPeriod.Week -> R.string.paywall_period_week
                            PlanPeriod.Month -> R.string.paywall_period_month
                            PlanPeriod.Year, PlanPeriod.Other -> R.string.paywall_period_year
                        },
                    ),
                    style = Posely.type.body,
                    color = if (selected) colors.onSticker else colors.inkMuted,
                )
                plan.freeTrialPeriod?.let { trial ->
                    Text(
                        stringResource(R.string.paywall_free_trial, trialLabel(trial)),
                        style = Posely.type.caption,
                        color = if (selected) colors.onSticker else colors.ink,
                    )
                }
            }
            if (plan.isBestValue) {
                Box { StickerTag(text = stringResource(R.string.paywall_best_value), color = colors.pink) }
            }
        }
    }
}

/** "P3D" → "3d", "P1W" → "1w": compact and language-neutral. */
private fun trialLabel(iso: String): String = iso.removePrefix("P").lowercase()
