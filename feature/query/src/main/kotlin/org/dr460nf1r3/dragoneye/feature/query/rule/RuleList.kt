package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.listing.CountChip
import org.dr460nf1r3.dragoneye.feature.query.listing.FilterBar
import org.dr460nf1r3.dragoneye.feature.query.listing.GroupTitle
import org.dr460nf1r3.dragoneye.feature.query.listing.ListingColumn
import org.dr460nf1r3.dragoneye.feature.query.listing.NoMatch
import org.dr460nf1r3.dragoneye.feature.query.listing.markedRowColors
import org.dr460nf1r3.dragoneye.feature.query.listing.text
import java.time.temporal.ChronoUnit

private const val ERROR_LINES = 3

@Composable
internal fun RuleList(
    loaded: FeedState.Loaded<RuleOverview>,
    time: ShownTime,
    chosen: String?,
    onChoose: (String) -> Unit,
    actions: RuleActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val overview = loaded.content
    val text = rememberTextFieldState(overview.filter.search)
    ListingColumn(
        loaded = loaded,
        time = time,
        actions = actions.list,
        insets = insets,
        modifier = modifier,
        rows = {
            if (overview.rules.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.rules_empty),
                        explanation = stringResource(R.string.rules_empty_hint),
                        modifier = Modifier.fillParentMaxHeight(),
                    )
                }
            } else {
                if (overview.groups.isEmpty()) {
                    item(key = "no match") {
                        NoMatch(
                            title = R.string.rules_no_match,
                            explanation = R.string.rules_no_match_hint,
                            onClear = {
                                text.clearText()
                                actions.list.onClearFilter()
                            },
                        )
                    }
                }
                overview.groups.forEach { group ->
                    group(group = group, time = time, chosen = chosen, onChoose = onChoose)
                }
            }
        },
        content = { if (overview.rules.isNotEmpty()) RuleFilterBar(overview, text, actions) },
    )
}

@Composable
private fun RuleFilterBar(
    overview: RuleOverview,
    text: TextFieldState,
    actions: RuleActions,
) {
    val counts = overview.counts
    val filter = overview.filter
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        FilterBar(text = text, hint = R.string.rules_search, onSearch = actions.list.onSearch) {
            Rule.State.entries.forEach { state ->
                CountChip(
                    state = state.label,
                    count = counts.states.getValue(state),
                    mark = state.mark,
                    isChosen = state in filter.states,
                    onToggle = { actions.onToggleState(state) },
                )
            }
            shownHealth(filter.health).forEach { health ->
                CountChip(
                    state = health.label,
                    count = counts.health.getValue(health),
                    mark = health.mark,
                    isChosen = health in filter.health,
                    onToggle = { actions.onToggleHealth(health) },
                )
            }
        }
        Text(
            stringResource(
                R.string.rules_summary,
                counts.alerting,
                counts.recording,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

// Nobody looks for the rules that work, but a link can have each filter, and the user must be able to remove it.
private fun shownHealth(chosen: Set<Rule.Health>): List<Rule.Health> =
    Rule.Health.entries.filter { it == Rule.Health.ERROR || it in chosen }

@get:StringRes
private val Rule.Health.label: Int
    get() =
        when (this) {
            Rule.Health.OK -> R.string.rules_ok
            Rule.Health.ERROR -> R.string.rules_failed
            Rule.Health.UNKNOWN -> R.string.rules_not_evaluated
        }

@Composable
@ReadOnlyComposable
private fun RuleGroup.evaluationText(time: ShownTime): String =
    lastEvaluation?.let { last ->
        stringResource(
            R.string.rules_group_evaluated,
            time.age(last, ChronoUnit.SECONDS),
            evaluationDuration.text(),
        )
    } ?: stringResource(R.string.rules_not_evaluated)

private fun LazyListScope.group(
    group: RuleOverview.Group,
    time: ShownTime,
    chosen: String?,
    onChoose: (String) -> Unit,
) {
    val source = group.source
    item(key = "group/${source.file}/${source.name}", contentType = "group") {
        GroupTitle(
            name = source.name,
            detail = source.file,
            state = source.evaluationText(time),
            modifier = Modifier.itemMotion(this),
        )
    }
    itemsIndexed(group.items, key = { _, item -> item.id }, contentType = { _, _ -> "rule" }) { index, item ->
        RuleRow(
            rule = item.rule,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = group.items.size),
            isChosen = item.id == chosen,
            onChoose = { onChoose(item.id) },
            modifier = Modifier.itemMotion(this).gapAbove(index, ListItemDefaults.SegmentedGap),
        )
    }
}

@Composable
private fun RuleRow(
    rule: Rule,
    shapes: ListItemShapes,
    isChosen: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = rule.evaluation.lastError
    SegmentedListItem(
        selected = isChosen,
        onClick = onChoose,
        shapes = shapes,
        colors = markedRowColors(rule.mark),
        leadingContent = { StatusMark(rule.mark, contentDescription = null) },
        supportingContent = {
            Column {
                Text(rule.stateText())
                if (error == null) {
                    Text(
                        text = rule.expression,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(error, maxLines = ERROR_LINES, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        modifier = modifier,
    ) {
        Text(rule.name, style = MaterialTheme.typography.titleMediumEmphasized)
    }
}
