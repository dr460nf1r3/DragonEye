package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** The tabs of a dashboard. Tabs in a row or in another tab have the quieter look that Material has for them. */
@Composable
internal fun PanelTabs(
    group: TabGroup,
    selected: String,
    onSelect: (String) -> Unit,
    margin: Dp,
    modifier: Modifier = Modifier,
) {
    val index = group.tabs.indexOfFirst { it.key == selected }.coerceAtLeast(0)
    val tabs: @Composable () -> Unit = {
        group.tabs.forEach { tab ->
            Tab(
                selected = tab.key == selected,
                onClick = { onSelect(tab.key) },
                text = { Text(tab.title.ifBlank { stringResource(R.string.dashboards_unnamed_tab) }, maxLines = 1) },
            )
        }
    }
    if (group.isInner) {
        SecondaryScrollableTabRow(selectedTabIndex = index, modifier = modifier, edgePadding = margin, tabs = tabs)
    } else {
        PrimaryScrollableTabRow(selectedTabIndex = index, modifier = modifier, edgePadding = margin, tabs = tabs)
    }
}
