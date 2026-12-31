package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ContentCard
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StarButton
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin

private const val TITLE_LINES = 2
private val CARD_HEIGHT = 156.dp

// With a larger font each card has a row of its own, so the heights do not need to be equal.
private const val LARGEST_SIDE_BY_SIDE = 1.3f

@Composable
internal fun StarredCard(
    dashboard: DashboardSummary,
    savedState: SavedState?,
    onOpen: () -> Unit,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    HeroCard(
        title = dashboard.title,
        detail = {
            if (savedState != null) {
                SavedText(savedState)
            } else {
                dashboard.folder?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        },
        onClick = onOpen,
        modifier = modifier.asCard(dashboard.uid, DashboardOrigin.STARRED, sharedElements),
    ) {
        StarButton(
            title = dashboard.title,
            isStarred = dashboard.isStarred,
            onStar = onStar,
            modifier = Modifier.iconAtEnd(isAtTop = true),
        )
    }
}

@Composable
private fun Modifier.asCard(
    uid: String,
    origin: DashboardOrigin,
    sharedElements: SharedElements?,
): Modifier =
    padding(top = MaterialTheme.spacing.cardGap)
        .sharedWith(sharedElements, SharedKey.DashboardItem(uid, origin))

/** A dashboard with the last time when it was open. */
@Composable
internal fun RecentCard(
    recent: RecentItem,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    val dashboard = recent.dashboard
    ContentCard(
        onOpen = onOpen,
        gap = MaterialTheme.spacing.lineGap,
        modifier = modifier.asCard(dashboard.uid, DashboardOrigin.RECENT, sharedElements),
    ) {
        Text(
            text = dashboard.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = timeText().visit(time = recent.openedAt, now = currentMinute()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroCard(
    title: String,
    detail: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .heightIn(min = CARD_HEIGHT * LocalDensity.current.fontScale.coerceAtMost(LARGEST_SIDE_BY_SIDE))
                    .padding(spacing.cardPadding),
        ) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth(), content = content)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                ProvideTextStyle(MaterialTheme.typography.bodyMedium, detail)
            }
        }
    }
}

@Composable
internal fun DashboardRow(
    dashboard: DashboardSummary,
    savedState: SavedState?,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onStar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    ListRow(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        trailingContent = {
            StarButton(
                title = dashboard.title,
                isStarred = dashboard.isStarred,
                onStar = onStar,
                modifier = Modifier.iconAtEnd(),
            )
        },
        supportingContent = supportOf(dashboard, savedState),
        modifier = modifier.sharedWith(sharedElements, SharedKey.DashboardItem(dashboard.uid, DashboardOrigin.FOLDER)),
    ) {
        Text(dashboard.title)
    }
}

private fun supportOf(
    dashboard: DashboardSummary,
    savedState: SavedState?,
): (@Composable () -> Unit)? =
    when {
        savedState != null -> {
            { SavedText(savedState) }
        }

        dashboard.tags.isEmpty() -> {
            null
        }

        else -> {
            { Text(dashboard.tags.joinToString(separator = " · "), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
