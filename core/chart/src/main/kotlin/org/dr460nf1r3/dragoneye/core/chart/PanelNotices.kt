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
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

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
    Column(modifier) {
        if (data.unsupportedTransformations.isNotEmpty()) {
            PanelNotice(
                stringResource(R.string.chart_transformations, data.unsupportedTransformations.joinToString()),
                Severity.INFO,
            )
        }
        key(refused) { RegexNotices(refused) }
        data.errors.forEach { (refId, message) ->
            PanelNotice(stringResource(R.string.chart_query_failed, refId, message), Severity.CRITICAL)
        }
    }
}

// The panel below finds some of them in the same composition, which does not start this part again.
@Composable
private fun RegexNotices(refused: RefusedExpressions) {
    val shown by produceState(refused.all, refused) { snapshotFlow { refused.all }.collect { value = it } }
    shown.forEach { regex ->
        val text = if (regex.isSlow) R.string.chart_slow_regex else R.string.chart_unread_regex
        PanelNotice(stringResource(text, regex.expression), Severity.WARNING)
    }
}
