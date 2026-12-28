package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.KeptNotice
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.RefusedStarNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.absenceOf
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ends
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.component.onSpaceChanged
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sides
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventAction
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelArrangement
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelBand
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelBandLayout
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.bandsOf
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkChips
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.variable.VariableChips
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val CLOSED_ARROW = -90f
private const val EMPTY_SHARE = 0.7f

// The width is the one of the pane, because a list can be next to the dashboard.
private fun arrangementFor(width: Dp): PanelArrangement =
    when {
        width < WindowWidth.Medium -> PanelArrangement.ONE_COLUMN
        width < WindowWidth.Expanded -> PanelArrangement.TWO_COLUMNS
        else -> PanelArrangement.GRID
    }

@Composable
internal fun DashboardPanels(
    state: DashboardState.Content,
    files: PanelFiles,
    onAction: (DashboardAction) -> Unit,
    onOpenVariable: (String) -> Unit,
    margins: PaddingValues,
    modifier: Modifier = Modifier,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier = { original, _ -> original },
) {
    val sides = margins.sides()
    BoxWithConstraints(modifier) {
        val arrangement = arrangementFor(maxWidth)
        MeasureEvents(maxWidth, onAction)
        val bands =
            remember(state.rows, arrangement) { state.rows.associate { it.key to bandsOf(it.panels, arrangement) } }
        val scroll = rememberLazyListState()
        StayAtTop(scroll, listOfNotNull(state.refusedStar?.let { "star" }, state.problem?.let { "problem" }))
        LazyColumn(
            state = scroll,
            contentPadding = margins.ends(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            notices(state, onAction, Modifier.padding(sides))
            chips(state = state, onOpenVariable = onOpenVariable, onAction = onAction, sides = sides)
            if (state.rows.all { it.panels.isEmpty() }) {
                item(key = "empty") {
                    NoPanels(Modifier.fillParentMaxHeight(EMPTY_SHARE))
                }
            }
            state.rows.forEach { row ->
                row.title?.let { title ->
                    item(key = "row/${row.key}", contentType = "row") {
                        RowHeader(
                            title = title,
                            row = row,
                            sides = sides,
                            onToggle = { onAction(DashboardAction.ToggleRow(row.key)) },
                        )
                    }
                }
                if (!row.isCollapsed) {
                    items(bands.getValue(row.key), key = { it.key }, contentType = { "band" }) { band ->
                        Band(
                            band = band,
                            state = state,
                            files = files,
                            onAction = onAction,
                            modifier = Modifier.padding(sides),
                            sharedPanel = sharedPanel,
                        )
                    }
                }
            }
        }
    }
}

// The space for all charts is known before the first one of them.
@Composable
private fun MeasureEvents(
    width: Dp,
    onAction: (DashboardAction) -> Unit,
) {
    val currentOnAction by rememberUpdatedState(onAction)
    SideEffect(width) { currentOnAction(DashboardAction.ChangeEvents(EventAction.Measure(width.value.toInt()))) }
}

private val PanelBand.key: String get() = "band/${panels.first().panel.key.value}"

private fun LazyListScope.notices(
    state: DashboardState.Content,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier,
) {
    state.refusedStar?.let { refused ->
        item(key = "star", contentType = "notice") {
            RefusedStarNotice(
                refused = refused,
                onRetry = { onAction(DashboardAction.Star(refused.isStarred)) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = Modifier.itemMotion(this).then(modifier),
            )
        }
    }
    state.problem?.let { problem ->
        item(key = "problem", contentType = "notice") {
            KeptNotice(
                error = problem,
                readAt = state.time?.readAt,
                onRetry = { onAction(DashboardAction.Refresh) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = Modifier.itemMotion(this).then(modifier),
            )
        }
    }
    if (state.snapshot != null && state.problem != null) {
        item(key = "fixed", contentType = "text") {
            Text(
                text = stringResource(R.string.dashboards_saved_choices),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun NoPanels(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.dashboards_no_panels),
        explanation = stringResource(R.string.dashboards_no_panels_hint),
        modifier = modifier,
    )
}

@Composable
private fun Band(
    band: PanelBand,
    state: DashboardState.Content,
    files: PanelFiles,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier,
) {
    PanelBandLayout(band, modifier) { panel ->
        PanelCard(
            panel = panel,
            result = state.results[panel.key],
            absence = state.snapshot?.absenceOf(panel.key),
            isOlder = state.isOlder(panel.key),
            events = StableList(state.events[panel.key].orEmpty()),
            zone = state.zoneOf(panel.key),
            files = files,
            onOpen = { onAction(DashboardAction.OpenPanel(panel.key)) },
            onUseList = { onAction(it.toDashboardAction()) },
            modifier = sharedPanel(Modifier.reportWidth(panel, onAction), panel.key),
        )
    }
}

private fun ListingAction.toDashboardAction(): DashboardAction =
    when (this) {
        is ListingAction.OpenLink -> DashboardAction.OpenLink(link)
        is ListingAction.PermitFeed -> DashboardAction.PermitFeed(host)
        is ListingAction.Leave -> DashboardAction.UseList(this)
    }

// The queries need the width, and only the panels on the screen are queried.
@Composable
private fun Modifier.reportWidth(
    panel: Panel,
    onAction: (DashboardAction) -> Unit,
): Modifier {
    if (panel.isStatic) return this
    val currentOnAction by rememberUpdatedState(onAction)
    DisposableEffect(panel.key) {
        onDispose { currentOnAction(DashboardAction.ShowPanel(panel.key, width = null)) }
    }
    return onSpaceChanged(panel.content) { samples, _ -> onAction(DashboardAction.ShowPanel(panel.key, samples)) }
}

@Composable
@ReadOnlyComposable
private fun panelCount(count: Int): String =
    LocalResources.current.getQuantityString(R.plurals.dashboards_panel_count, count, count)

@Composable
private fun RowHeader(
    title: String,
    row: PanelRow,
    sides: PaddingValues,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val action =
        stringResource(if (row.isCollapsed) R.string.dashboards_expand_row else R.string.dashboards_collapse_row)
    val state =
        stringResource(if (row.isCollapsed) R.string.dashboards_row_collapsed else R.string.dashboards_row_expanded)
    val turn by animateFloatAsState(
        targetValue = if (row.isCollapsed) CLOSED_ARROW else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "arrow of a row",
    )
    Surface(
        onClick = onToggle,
        modifier =
            modifier.semantics {
                heading()
                stateDescription = state
                onClick(label = action, action = null)
            },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(sides),
        ) {
            Icon(painterResource(Icons.drawable.ui_drop_down), contentDescription = null, Modifier.rotate(turn))
            Text(
                text = title.ifBlank { stringResource(R.string.dashboards_unnamed_row) },
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.weight(1f),
            )
            if (row.isCollapsed) {
                Text(
                    text = panelCount(row.panels.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun LazyListScope.chips(
    state: DashboardState.Content,
    onOpenVariable: (String) -> Unit,
    onAction: (DashboardAction) -> Unit,
    sides: PaddingValues,
) {
    if (state.variables.isNotEmpty()) {
        item(key = "variables", contentType = "variables") {
            VariableChips(state, onOpenVariable, sides)
        }
    }
    if (state.links.isNotEmpty()) {
        item(key = "links", contentType = "links") {
            LinkChips(
                state = state,
                onOpen = { onAction(DashboardAction.OpenLink(it)) },
                contentPadding = sides,
            )
        }
    }
}
