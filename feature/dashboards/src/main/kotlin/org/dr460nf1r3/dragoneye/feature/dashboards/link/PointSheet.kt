package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The links of a value that the user touched. */
@Composable
internal fun PointSheet(
    value: PointedValue,
    onOpen: (ResolvedLink) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) {
        PointChoice(value, onOpen)
    }
}

@Composable
internal fun PointChoice(
    value: PointedValue,
    onOpen: (ResolvedLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        if (value.name.isBlank()) {
            value.text
        } else {
            stringResource(Icons.string.ui_name_and_value, value.name, value.text)
        }
    ChoicePage(title = title, modifier = modifier) { Links(StableList(value.links), onOpen) }
}

@Composable
private fun ColumnScope.Links(
    links: StableList<ResolvedLink>,
    onOpen: (ResolvedLink) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(links) { index, link ->
            SegmentedListItem(
                onClick = { onOpen(link) },
                enabled = link.target !is ResolvedLink.Target.Refused,
                shapes = ListItemDefaults.segmentedShapes(index = index, count = links.size),
                colors = rowColors(),
                leadingContent = { LinkIcon(link) },
                supportingContent =
                    (link.target as? ResolvedLink.Target.Refused)?.run {
                        { Text(stringResource(R.string.dashboards_link_unsafe, address)) }
                    },
            ) {
                Text(link.name())
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PointChoicePreview() {
    val link = ResolvedLink("Host", ResolvedLink.Target.OneDashboard("host", DashboardStart()))
    DragonEyeTheme(isMotionRemoved = false) {
        PointChoice(PointedValue(name = "web-1", text = "50%", links = listOf(link)), onOpen = {})
    }
}
