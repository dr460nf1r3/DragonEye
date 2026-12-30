package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ListWithDetail
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.listing.ListingScaffold
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun RulesScreen(
    state: FeedState<RuleOverview>,
    zone: ZoneId,
    actions: RuleActions,
    modifier: Modifier = Modifier,
) {
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    ListingScaffold(
        title = R.string.rules_title,
        listing = state,
        actions = actions.list,
        modifier = modifier,
    ) { loaded, insets ->
        RulePanes(
            loaded = loaded,
            time = ShownTime(loaded.time.readAt, zone),
            chosen = chosen,
            onChoose = { chosen = it },
            actions = actions,
            insets = insets,
        )
    }
}

// An expanded window has a place for the rule next to the list. A smaller one shows it in a sheet.
@Composable
internal fun RulePanes(
    loaded: FeedState.Loaded<RuleOverview>,
    time: ShownTime,
    chosen: String?,
    onChoose: (String?) -> Unit,
    actions: RuleActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val item = loaded.content.rules[chosen]
    BoxWithConstraints(modifier) {
        val isExpanded = maxWidth >= WindowWidth.Expanded
        val pane: @Composable () -> Unit = {
            if (item == null) ChooseRule() else RuleDetail(item = item, time = time, actions = actions, onClose = null)
        }
        ListWithDetail(
            insets = insets,
            detail = pane.takeIf { isExpanded && loaded.content.rules.isNotEmpty() },
        ) { listInsets ->
            RuleList(
                loaded = loaded,
                time = time,
                chosen = chosen,
                onChoose = onChoose,
                actions = actions,
                insets = listInsets,
            )
        }
        if (!isExpanded && item != null) {
            ChoiceSheet(onDismiss = { onChoose(null) }) { onClose ->
                RuleDetail(
                    item = item,
                    time = time,
                    actions = actions.leaving { onChoose(null) },
                    onClose = onClose,
                )
            }
        }
    }
}

// The sheet is a window above all screens, so it must close before another screen opens.
private fun RuleActions.leaving(close: () -> Unit): RuleActions =
    copy(
        onOpenConsole = { query ->
            close()
            onOpenConsole(query)
        },
        onOpenAlerts = { matchers ->
            close()
            onOpenAlerts(matchers)
        },
    )

@Composable
private fun ChooseRule() {
    EmptyState(
        title = stringResource(R.string.rules_choose),
        explanation = stringResource(R.string.rules_choose_hint),
    )
}

@PreviewLightDark
@Composable
private fun RulesScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        RulesScreen(FeedState.NoProfile, zone = ZoneOffset.UTC, actions = RuleActions())
    }
}
