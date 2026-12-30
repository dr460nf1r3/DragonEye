package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.panel.icon
import org.dr460nf1r3.dragoneye.core.chart.panel.reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** The icon at the start tells if a link leaves the app, and a link that the app does not open says why. */
@Composable
internal fun ColumnScope.LinkRows(
    links: StableList<ResolvedLink>,
    onOpen: (ResolvedLink) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(links) { index, link ->
            ListRow(
                onClick = { onOpen(link) },
                isEnabled = link.target !is ResolvedLink.Target.Refused,
                shapes = ListItemDefaults.segmentedShapes(index = index, count = links.size),
                leadingContent = { Icon(painterResource(link.target.icon), link.iconDescription()) },
                supportingContent =
                    (link.target as? ResolvedLink.Target.Refused)?.let { { Text(it.reason()) } },
            ) {
                Text(link.name())
            }
        }
    }
}

/** The words for the icon, or null if it does not say more than the name of the link. */
@Composable
@ReadOnlyComposable
internal fun ResolvedLink.iconDescription(): String? =
    if (target is ResolvedLink.Target.Browser) stringResource(R.string.dashboards_link_browser) else null

@Composable
internal fun ResolvedLink.name(): String = title.ifBlank { stringResource(R.string.dashboards_title) }
