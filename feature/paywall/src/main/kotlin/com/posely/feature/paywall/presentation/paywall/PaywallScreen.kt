package com.posely.feature.paywall.presentation.paywall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.posely.data.monetization.domain.model.PlanPeriod
import com.posely.designsystem.R
import com.posely.designsystem.component.StickerButton
import com.posely.designsystem.component.StickerIconButton
import com.posely.designsystem.error.appErrorMessage
import com.posely.designsystem.icon.PoselyIcons
import com.posely.designsystem.theme.Posely
import com.posely.designsystem.theme.PoselyTheme
import com.posely.feature.paywall.presentation.paywall.components.PaywallHero
import com.posely.feature.paywall.presentation.paywall.components.PlanCard
import com.posely.feature.paywall.presentation.paywall.model.PlanUiModel

@Composable
fun PaywallScreen(state: PaywallUiState, snackbar: SnackbarHostState, onAction: (PaywallUiAction) -> Unit) {
    val colors = Posely.colors
    Box(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
            StickerIconButton(
                icon = PoselyIcons.Close,
                contentDescription = stringResource(R.string.action_close),
                onClick = { onAction(PaywallUiAction.OnCloseClick) },
            )
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PaywallHero()
                Text(stringResource(R.string.paywall_title), style = Posely.type.display, color = colors.ink)
                Text(stringResource(R.string.paywall_subtitle), style = Posely.type.headline, color = colors.inkMuted)
                listOf(
                    R.string.paywall_benefit_1,
                    R.string.paywall_benefit_2,
                    R.string.paywall_benefit_3,
                    R.string.paywall_benefit_4,
                ).forEach { benefit ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(PoselyIcons.Check, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
                        Text(stringResource(benefit), style = Posely.type.body, color = colors.ink)
                    }
                }
                when {
                    state.isLoading -> CircularProgressIndicator(color = colors.ink, modifier = Modifier.align(Alignment.CenterHorizontally))
                    !state.isOnline && state.plans.isEmpty() -> Text(stringResource(R.string.paywall_offline), style = Posely.type.body, color = colors.ink)
                    state.error != null -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(appErrorMessage(state.error.type), style = Posely.type.body, color = colors.ink)
                        StickerButton(text = stringResource(R.string.action_retry), onClick = { onAction(PaywallUiAction.OnRetryClick) })
                    }
                    state.plans.isEmpty() -> Text(stringResource(R.string.paywall_unavailable), style = Posely.type.body, color = colors.ink)
                    else -> Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        state.plans.forEach { plan ->
                            PlanCard(
                                plan = plan,
                                selected = plan.basePlanId == state.selectedBasePlanId,
                                onClick = { onAction(PaywallUiAction.OnPlanClick(plan.basePlanId)) },
                            )
                        }
                    }
                }
            }
            StickerButton(
                text = stringResource(R.string.paywall_cta),
                onClick = { onAction(PaywallUiAction.OnContinueClick) },
                enabled = state.selectedBasePlanId != null && state.isOnline,
                loading = state.isPurchasing,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { onAction(PaywallUiAction.OnRestoreClick) }, enabled = !state.isRestoring) {
                    Text(stringResource(R.string.paywall_restore), style = Posely.type.label, color = colors.ink)
                }
            }
            Text(
                stringResource(R.string.paywall_terms),
                style = Posely.type.caption,
                color = colors.inkMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Preview
@Composable
private fun PaywallScreenPreview() {
    PoselyTheme {
        PaywallScreen(
            state = PaywallUiState(
                isLoading = false,
                plans = listOf(
                    PlanUiModel("weekly", "Rs 450", PlanPeriod.Week, null, isBestValue = false),
                    PlanUiModel("yearly", "Rs 4,500", PlanPeriod.Year, "P3D", isBestValue = true),
                ),
                selectedBasePlanId = "yearly",
            ),
            snackbar = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}
