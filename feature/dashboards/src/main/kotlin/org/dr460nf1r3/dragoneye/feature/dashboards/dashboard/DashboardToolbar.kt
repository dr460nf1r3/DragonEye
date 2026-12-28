package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.time.TimeButton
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
    HorizontalFloatingToolbar(expanded = true, modifier = modifier) {
        TimeButton(
            window = state.window,
            zone = state.zone,
            onClick = onOpenTime,
            isEnabled = state.snapshot == null,
            modifier = Modifier.weight(1f, fill = false).align(Alignment.CenterVertically),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.itemGap))
        RefreshButton(
            interval = state.refresh,
            isIntervalEnabled = state.snapshot == null,
            onRefresh = { onAction(DashboardAction.Refresh) },
            onChoose = { onAction(DashboardAction.RefreshEvery(it)) },
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

@Composable
private fun RefreshButton(
    interval: Duration?,
    isIntervalEnabled: Boolean,
    onRefresh: () -> Unit,
    onChoose: (Duration?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box(modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onRefresh()
                    },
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
                    isEnabled = isIntervalEnabled,
                    onOpenChange = { isOpen = it },
                )
            },
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            val intervals = (REFRESH_INTERVALS + listOfNotNull(interval)).distinct().sorted()
            (listOf(null) + intervals).forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.text()) },
                    onClick = {
                        isOpen = false
                        onChoose(choice)
                    },
                    leadingIcon = { if (choice == interval) ChosenMark() else Box(Modifier.size(24.dp)) },
                    modifier = Modifier.semantics { selected = choice == interval },
                )
            }
        }
    }
}

@Composable
private fun IntervalButton(
    interval: Duration?,
    isOpen: Boolean,
    isEnabled: Boolean,
    onOpenChange: (Boolean) -> Unit,
) {
    val name = stringResource(R.string.dashboards_refresh_interval)
    val value = interval.text()
    SplitButtonDefaults.TrailingButton(
        checked = isOpen,
        onCheckedChange = onOpenChange,
        enabled = isEnabled,
        modifier =
            Modifier.semantics {
                contentDescription = name
                stateDescription = value
            },
    ) {
        Text(value)
        Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null)
    }
}

@Composable
private fun ChosenMark() {
    Icon(painterResource(Icons.drawable.ui_done), contentDescription = null)
}

// The short form of Grafana, for example "30s".
@Composable
@ReadOnlyComposable
private fun Duration?.text(): String = this?.toString() ?: stringResource(R.string.dashboards_refresh_off)
