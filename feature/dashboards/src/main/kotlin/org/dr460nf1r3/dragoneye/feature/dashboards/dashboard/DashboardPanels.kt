package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.variableview.VariableBar
import org.dr460nf1r3.dragoneye.core.variableview.VariablePage
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SnapshotNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ends
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.component.onSpaceChanged
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sides
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelArrangement
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelBand
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.PanelBandLayout
import org.dr460nf1r3.dragoneye.feature.dashboards.layout.bandsOf
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkChips
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val CLOSED_ARROW = -90f
private const val NOTICE = "notice"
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
    onOpenVariable: (VariablePage) -> Unit,
    margins: PaddingValues,
    modifier: Modifier = Modifier,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier = { original, _ -> original },
) {
    val sides = margins.sides()
    BoxWithConstraints(modifier) {
        val arrangement = arrangementFor(maxWidth)
        val bands =
            remember(state.rows, arrangement) { state.rows.associate { it.key to bandsOf(it.panels, arrangement) } }
        LazyColumn(
            contentPadding = margins.ends(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            notices(state, onAction, Modifier.padding(sides))
            variables(section = null, state = state, onOpen = onOpenVariable, onAction = onAction, sides = sides)
            if (state.links.isNotEmpty()) {
                item(key = "links", contentType = "links") {
                    LinkChips(
                        links = StableList(state.links),
                        onOpen = { onAction(DashboardAction.OpenLink(it)) },
                        contentPadding = sides,
                    )
                }
            }
            if (state.rows.all { it.panels.isEmpty() }) {
                item(key = "empty") {
                    NoPanels(Modifier.fillParentMaxHeight(EMPTY_SHARE))
                }
            }
            state.rows.forEach { row ->
                heading(row, onAction, sides)
                if (!row.isCollapsed) {
                    variables(section = row, state = state, onOpen = onOpenVariable, onAction = onAction, sides = sides)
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

private val PanelBand.key: String get() = "band/${panels.first().panel.key.value}"

private fun LazyListScope.heading(
    row: PanelRow,
    onAction: (DashboardAction) -> Unit,
    sides: PaddingValues,
) {
    row.tabs?.let { group ->
        item(key = "tabs/${group.parent}", contentType = "tabs") {
            PanelTabs(
                group = group,
                selected = row.key,
                onSelect = { onAction(DashboardAction.ShowTab(parent = group.parent, tab = it)) },
                margin = sides.calculateStartPadding(LocalLayoutDirection.current),
            )
        }
    }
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
}

// The variables of the whole dashboard have no section.
private fun LazyListScope.variables(
    section: PanelRow?,
    state: DashboardState.Content,
    onOpen: (VariablePage) -> Unit,
    onAction: (DashboardAction) -> Unit,
    sides: PaddingValues,
) {
    val variables = section?.variables ?: state.variables
    if (variables.isEmpty()) return
    item(key = "variables/${section?.key.orEmpty()}", contentType = "variables") {
        VariableBar(
            variables = StableList(variables),
            onOpen = onOpen,
            onEvent = { onAction(DashboardAction.ChangeVariables(it)) },
            contentPadding = sides,
            section = section?.let { SectionKey(it.key) },
            isEnabled = state.snapshot == null,
            isResettable = section == null && state.hasOwnValues,
        )
    }
}

private fun LazyListScope.notices(
    state: DashboardState.Content,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier,
) {
    if (state.snapshot != null) {
        item(key = "snapshot", contentType = NOTICE) {
            SnapshotNotice(state.snapshot, modifier)
        }
    }
    items(state.notices.toList(), key = { "notice/$it" }, contentType = { NOTICE }) { UnreadPart(it, modifier) }
    if (state.problem != null && state.snapshot == null) {
        item(key = "problem", contentType = NOTICE) {
            ErrorCard(
                error = state.problem,
                onRetry = { onAction(DashboardAction.Refresh) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun UnreadPart(
    notice: DashboardNotice,
    modifier: Modifier = Modifier,
) {
    val (title, explanation) =
        when (notice) {
            DashboardNotice.SIMPLIFIED_SECTIONS -> {
                R.string.dashboards_simplified to R.string.dashboards_simplified_hint
            }

            DashboardNotice.MISSING_SHARED_VARIABLES -> {
                R.string.dashboards_shared_missing to R.string.dashboards_shared_missing_hint
            }

            DashboardNotice.TOO_MANY_PANELS -> {
                R.string.dashboards_many_panels to R.string.dashboards_many_panels_hint
            }

            DashboardNotice.TOO_MANY_COPIES -> {
                R.string.dashboards_many_copies to R.string.dashboards_many_copies_hint
            }
        }
    NoticeCard(
        severity = Severity.INFO,
        title = stringResource(title),
        explanation = stringResource(explanation),
        modifier = modifier,
    )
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
            isSnapshot = state.snapshot != null,
            zone = state.zoneOf(panel.key),
            files = files,
            onOpen = { onAction(DashboardAction.OpenPanel(panel.key)) },
            onUseList = { onAction(it.toDashboardAction()) },
            modifier = sharedPanel(Modifier.reportWidth(panel, onAction), panel.key),
        )
    }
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
    return onSpaceChanged(panel.content) { onAction(DashboardAction.ShowPanel(panel.key, it)) }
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
