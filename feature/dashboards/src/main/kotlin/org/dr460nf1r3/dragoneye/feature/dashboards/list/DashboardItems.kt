package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StarButton
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sharedWith
import org.dr460nf1r3.dragoneye.feature.dashboards.component.text

private const val TITLE_LINES = 2
private val CARD_HEIGHT = 156.dp

// With a larger font each card has a row of its own, so the heights do not need to be equal.
private const val LARGEST_SIDE_BY_SIDE = 1.3f

@Composable
internal fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMediumEmphasized,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
internal fun StarredCard(
    dashboard: DashboardSummary,
    onOpen: () -> Unit,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    HeroCard(
        title = dashboard.title,
        detail = dashboard.folder,
        onClick = onOpen,
        modifier = modifier.sharedWith(sharedElements, SharedKey.DashboardCard(dashboard.uid)),
    ) {
        StarButton(dashboard.title, dashboard.isStarred, onStar)
    }
}

@Composable
internal fun KeptCard(
    dashboard: KeptDashboard,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    HeroCard(
        title = dashboard.title,
        detail = dashboard.age.text(),
        onClick = onOpen,
        modifier = modifier.sharedWith(sharedElements, SharedKey.DashboardCard(dashboard.uid)),
    ) {
        Icon(
            painter = painterResource(R.drawable.dashboards_snapshot),
            contentDescription = null,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun HeroCard(
    title: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.padding(bottom = 6.dp).fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .heightIn(min = CARD_HEIGHT * LocalDensity.current.fontScale.coerceAtMost(LARGEST_SIDE_BY_SIDE))
                    .padding(start = 20.dp, top = 4.dp, end = 4.dp, bottom = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth(), content = content)
            Column(Modifier.padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DashboardRow(
    dashboard: DashboardSummary,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        trailingContent = { StarButton(dashboard.title, dashboard.isStarred, onStar) },
        supportingContent =
            if (dashboard.tags.isEmpty()) {
                null
            } else {
                { Text(dashboard.tags.joinToString(separator = " · "), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        modifier = modifier,
    ) {
        Text(dashboard.title)
    }
}
