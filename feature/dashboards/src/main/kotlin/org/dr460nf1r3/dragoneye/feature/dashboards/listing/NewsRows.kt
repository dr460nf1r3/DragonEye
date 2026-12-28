package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.auth.network.isLocalAddress
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelMessage

/** The entries of a feed. The first look at a feed asks for the permission, because its server is not in the stack. */
@Composable
internal fun NewsRows(
    items: NewsItems,
    time: ShownTime,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lines = remember(items) { ListingLines(items.entries.map(::NewsLine)) }
    val problem = items.problem
    if (problem == Problem.LOCKED) {
        val place = stringResource(R.string.dashboards_news_locked_local).takeIf { isLocalAddress(items.host) }
        PanelMessage(
            severity = Severity.INFO,
            title = stringResource(R.string.dashboards_news_locked, items.host),
            modifier = modifier,
            explanation = listOfNotNull(place, stringResource(R.string.dashboards_news_locked_hint)).joinToString(" "),
            isLarge = isLarge,
        ) {
            Button(
                onClick = { onAction(ListingAction.PermitFeed(items.host)) },
                modifier = Modifier.padding(top = MaterialTheme.spacing.itemGap),
            ) {
                Text(stringResource(R.string.dashboards_news_load))
            }
        }
    } else if (problem != null) {
        PanelMessage(Severity.WARNING, problem.text(items.host), modifier)
    } else if (lines.values.isEmpty()) {
        PanelMessage(Severity.NEUTRAL, stringResource(R.string.dashboards_news_empty), modifier)
    } else {
        Lines(lines, isLarge, modifier) { line ->
            NewsRow(entry = line.entry, time = time, isLarge = isLarge, onAction = onAction)
        }
    }
}

@Composable
private fun NewsRow(
    entry: NewsItems.Entry,
    time: ShownTime,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = entry.title.ifEmpty { stringResource(R.string.dashboards_news_no_title) }
    val texts = listOfNotNull(entry.date?.let { time.moment(it) }, entry.text.ifEmpty { null })
    ListingRow(
        title = title,
        details = ListingDetails(if (isLarge) texts else listOf(texts.joinToString(" · "))),
        isLarge = isLarge,
        modifier = modifier,
        clickLabel = stringResource(R.string.dashboards_news_open),
        onClick = entry.target?.let { target -> { onAction(ListingAction.OpenLink(ResolvedLink(title, target))) } },
    )
}

@Composable
@ReadOnlyComposable
private fun Problem.text(host: String): String =
    when (this) {
        Problem.LOCKED -> stringResource(R.string.dashboards_news_locked, host)
        Problem.NO_ADDRESS -> stringResource(R.string.dashboards_news_no_address)
        Problem.NOT_ENCRYPTED -> stringResource(R.string.dashboards_news_not_encrypted)
        Problem.UNREACHABLE -> stringResource(R.string.dashboards_news_unreachable, host)
        Problem.REFUSED -> stringResource(R.string.dashboards_news_refused, host)
        Problem.TOO_LARGE -> stringResource(R.string.dashboards_news_too_large)
        Problem.NO_FEED -> stringResource(R.string.dashboards_news_no_feed, host)
    }
