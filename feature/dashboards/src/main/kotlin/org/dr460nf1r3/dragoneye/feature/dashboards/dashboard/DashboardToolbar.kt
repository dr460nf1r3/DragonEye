package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.chart.time.TimeButton
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.time.REFRESH_INTERVALS
import kotlin.time.Duration
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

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
        TimeButton(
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

// The layout of the two buttons sets the smallest target to zero for them.
@Composable
private fun RefreshButton(
    interval: Duration?,
    intervalProblem: String?,
    onRefresh: () -> Unit,
    onChoose: (Duration?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val target = LocalMinimumInteractiveComponentSize.current
    val choices = listOf(null) + (REFRESH_INTERVALS + listOfNotNull(interval)).distinct().sorted()
    val entries =
        choices.map { Menu.Entry(it.text(), onClick = { onChoose(it) }, isChosen = it == interval) }
    MenuAnchor(Menu(entries), modifier) { isOpen, onOpenChange ->
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onRefresh()
                    },
                    modifier = Modifier.heightIn(min = target),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.dashboards_refresh),
                        contentDescription = stringResource(R.string.dashboards_refresh),
                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                    )
                }
            },
            trailingButton = {
                IntervalButton(
                    interval = interval,
                    isOpen = isOpen,
                    disabledReason = intervalProblem,
                    onOpenChange = onOpenChange,
                    modifier = Modifier.heightIn(min = target),
                )
            },
        )
    }
}

@Composable
private fun IntervalButton(
    interval: Duration?,
    isOpen: Boolean,
    disabledReason: String?,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(R.string.dashboards_refresh_interval)
    val value = interval.text()
    val description =
        disabledReason?.let { stringResource(R.string.dashboards_value_and_reason, value, it) } ?: value
    SplitButtonDefaults.TrailingButton(
        checked = isOpen,
        onCheckedChange = onOpenChange,
        enabled = disabledReason == null,
        modifier =
            modifier.semantics {
                contentDescription = name
                stateDescription = description
            },
    ) {
        Text(value)
        Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null)
    }
}

// Without its own input, the toolbar gives a tap beside a button to the panel behind it.
private fun Modifier.keepsTaps(): Modifier = pointerInput(Unit) {}

// The short form of Grafana, for example "30s".
@Composable
@ReadOnlyComposable
private fun Duration?.text(): String = this?.toString() ?: stringResource(R.string.dashboards_refresh_off)
