package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.Choice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChoiceSheet

@Composable
internal fun LinkedSheet(
    linked: LinkedDashboards,
    onOpen: (ResolvedLink.Target.OneDashboard) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) {
        LinkedChoice(linked, onOpen)
    }
}

@Composable
internal fun LinkedChoice(
    linked: LinkedDashboards,
    onOpen: (ResolvedLink.Target.OneDashboard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Choice(title = linked.title, modifier = modifier) {
        when (linked) {
            is LinkedDashboards.Loading -> LoadingState()
            is LinkedDashboards.Failed -> Problem(linked)
            is LinkedDashboards.Found -> DashboardRows(linked, onOpen)
        }
    }
}

@Composable
private fun ColumnScope.Problem(linked: LinkedDashboards.Failed) {
    val message = linked.error.message()
    Text(message.title, style = MaterialTheme.typography.titleMedium)
    Text(message.explanation)
}

@Composable
private fun ColumnScope.DashboardRows(
    linked: LinkedDashboards.Found,
    onOpen: (ResolvedLink.Target.OneDashboard) -> Unit,
) {
    val dashboards = linked.dashboards
    if (dashboards.isEmpty()) Text(stringResource(R.string.dashboards_link_nothing))
    LazyColumn(
        modifier = Modifier.weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(dashboards, key = { _, dashboard -> dashboard.uid }) { index, dashboard ->
            SegmentedListItem(
                onClick = { onOpen(ResolvedLink.Target.OneDashboard(dashboard.uid, linked.start)) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = dashboards.size),
                supportingContent = dashboard.folder?.let { folder -> { Text(folder) } },
            ) {
                Text(dashboard.title)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LinkedChoicePreview() {
    val dashboards =
        listOf("Disks", "Network").map { title ->
            DashboardSummary(uid = title, title = title, folder = "Linux", tags = listOf("os"), isStarred = false)
        }
    DragonEyeTheme(isMotionRemoved = false) {
        LinkedChoice(LinkedDashboards.Found("Hosts", dashboards, DashboardStart()), onOpen = {})
    }
}
