package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.ListWithDetail
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListTime
import org.dr460nf1r3.dragoneye.feature.query.target.listing.Listing
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListingScaffold
import java.time.ZoneId
import java.time.ZoneOffset

private val EXPANDED = 840.dp

@Composable
internal fun RulesScreen(
    state: Listing<RuleOverview>,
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
            time = ListTime(loaded.loadedAt, zone),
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
    loaded: Listing.Loaded<RuleOverview>,
    time: ListTime,
    chosen: String?,
    onChoose: (String?) -> Unit,
    actions: RuleActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val item = loaded.content.rules[chosen]
    BoxWithConstraints(modifier) {
        val isExpanded = maxWidth >= EXPANDED
        val pane: @Composable () -> Unit = {
            if (item == null) ChooseRule() else RuleDetail(item, time, actions)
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
            ModalBottomSheet(onDismissRequest = { onChoose(null) }) {
                RuleDetail(item, time, actions.leaving { onChoose(null) })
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
        RulesScreen(Listing.NoProfile, zone = ZoneOffset.UTC, actions = RuleActions())
    }
}
