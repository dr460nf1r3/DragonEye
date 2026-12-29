package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.worst
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

/** If [PanelNotices] has a line for the data. */
public val PanelData.hasNotices: Boolean
    get() = errors.isNotEmpty() || refusedRegexes.isNotEmpty() || unsupportedTransformations.isNotEmpty()

/** What is missing in the [data] of a panel, as lines above its drawing. */
@Composable
public fun PanelNotices(
    data: PanelData,
    modifier: Modifier = Modifier,
) {
    PanelNotices(data, remember(SameObject(data)) { RefusedExpressions(data.refusedRegexes) }, modifier)
}

@Composable
internal fun PanelNotices(
    data: PanelData,
    refused: RefusedExpressions,
    modifier: Modifier = Modifier,
) {
    val notices = noticesOf(data, refused)
    Column(modifier) { notices.forEach { (text, severity) -> PanelNotice(text, severity) } }
}

/** A single mark for all notices, for a card without space for their lines. The full screen has the lines. */
@Composable
internal fun NoticeMark(
    data: PanelData,
    refused: RefusedExpressions,
    modifier: Modifier = Modifier,
) {
    val notices = noticesOf(data, refused)
    notices.map { it.severity }.worst()?.let { severity ->
        StatusMark(
            severity = severity,
            contentDescription = notices.joinToString { it.text },
            modifier = modifier,
            size = 16.dp,
        )
    }
}

private data class Notice(
    val text: String,
    val severity: Severity,
)

@Composable
private fun noticesOf(
    data: PanelData,
    refused: RefusedExpressions,
): List<Notice> {
    val transformations =
        data.unsupportedTransformations.takeIf { it.isNotEmpty() }?.let {
            Notice(stringResource(R.string.chart_transformations, it.joinToString()), Severity.INFO)
        }
    val expressions =
        key(refused) { refusedNow(refused) }.map { regex ->
            val text = if (regex.isSlow) R.string.chart_slow_regex else R.string.chart_unread_regex
            Notice(stringResource(text, regex.expression), Severity.WARNING)
        }
    val errors =
        data.errors.map { (refId, message) ->
            Notice(stringResource(R.string.chart_query_failed, refId, message), Severity.CRITICAL)
        }
    return listOfNotNull(transformations) + expressions + errors
}

// The panel below finds some of them in the same composition, which does not start this part again.
@Composable
private fun refusedNow(refused: RefusedExpressions): List<RefusedRegex> {
    val shown by produceState(refused.all, refused) { snapshotFlow { refused.all }.collect { value = it } }
    return shown
}
