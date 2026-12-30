package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.time.TimeBarButton
import org.dr460nf1r3.dragoneye.core.ui.button.BarChoice
import org.dr460nf1r3.dragoneye.core.ui.button.BarSplitButton
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.time.REFRESH_INTERVALS
import kotlin.time.Duration

/** The time and the refresh stay visible, because an operator changes them the most. */
@Composable
internal fun DashboardToolbar(
    state: DashboardState.Content,
    onOpenTime: () -> Unit,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val disabledReason = state.choiceProblem()
    HorizontalFloatingToolbar(expanded = true, modifier = modifier.keepsTaps()) {
        TimeBarButton(
            window = state.window,
            zone = state.zone,
            onClick = onOpenTime,
            disabledReason = disabledReason,
            modifier = Modifier.weight(1f, fill = false).align(Alignment.CenterVertically),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.itemGap))
        RefreshButton(
            interval = state.refresh,
            intervalProblem = disabledReason,
            onRefresh = { onAction(DashboardAction.Refresh) },
            onChoose = { onAction(DashboardAction.RefreshEvery(it)) },
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

@Composable
private fun RefreshButton(
    interval: Duration?,
    intervalProblem: String?,
    onRefresh: () -> Unit,
    onChoose: (Duration?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val choices = listOf(null) + (REFRESH_INTERVALS + listOfNotNull(interval)).distinct().sorted()
    val entries =
        choices.map { Menu.Entry(it.text(), onClick = { onChoose(it) }, isChosen = it == interval) }
    val value = interval.text()
    BarSplitButton(
        icon = R.drawable.dashboards_refresh,
        description = stringResource(R.string.dashboards_refresh),
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onRefresh()
        },
        choice =
            BarChoice(
                name = stringResource(R.string.dashboards_refresh_interval),
                value = value,
                menu = Menu(entries),
                state =
                    intervalProblem?.let { stringResource(R.string.dashboards_value_and_reason, value, it) } ?: value,
                isEnabled = intervalProblem == null,
            ),
        modifier = modifier,
    )
}

// Without its own input, the toolbar gives a tap beside a button to the panel behind it.
private fun Modifier.keepsTaps(): Modifier = pointerInput(Unit) {}

// The short form of Grafana, for example "30s".
@Composable
@ReadOnlyComposable
private fun Duration?.text(): String = this?.toString() ?: stringResource(R.string.dashboards_refresh_off)
