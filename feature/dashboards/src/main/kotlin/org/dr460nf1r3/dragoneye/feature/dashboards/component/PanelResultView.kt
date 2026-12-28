package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.ZoneId

private val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

/** A text or an unsupported panel needs no answer of the server. */
internal val Panel.isStatic: Boolean get() = content is PanelContent.Text || content is PanelContent.Unsupported

@Composable
internal fun PanelResultView(
    panel: Panel,
    result: PanelResult?,
    isSnapshot: Boolean,
    zone: ZoneId,
    modifier: Modifier = Modifier,
    chart: @Composable (PanelResult) -> Unit = { shown ->
        PanelChart(panel = panel, data = shown.answer?.data ?: NO_DATA, range = shown.answer?.range, zone = zone)
    },
) {
    Box(modifier) {
        when {
            panel.isStatic || result?.answer != null -> chart(result ?: PanelResult())
            isSnapshot -> PanelMessage(Severity.NEUTRAL, stringResource(R.string.dashboards_panel_not_saved))
            result?.error != null -> PanelError(result.error)
            else -> PanelLoading()
        }
    }
}

/** Says that the last refresh failed, and from when the visible data is. */
@Composable
internal fun StaleMark(
    result: PanelResult?,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    val answer = result?.answer
    val error = result?.error
    if (answer != null && error != null) {
        val time = timeText(zone).moment(answer.range.end)
        PanelMark(
            severity = error.severity,
            text = stringResource(R.string.dashboards_panel_stale, error.message().title, time),
            modifier = modifier,
        )
    }
}

/** Says that the panel has more data than the filters of the user permit. With [hasDetails] it names the queries. */
@Composable
internal fun UnfilteredMark(
    result: PanelResult?,
    modifier: Modifier = Modifier,
    hasDetails: Boolean = false,
) {
    val queries = result?.answer?.unfiltered.orEmpty()
    if (queries.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap), modifier = modifier) {
            PanelMark(Severity.WARNING, stringResource(R.string.dashboards_unfiltered))
            if (hasDetails) {
                Text(
                    text = stringResource(R.string.dashboards_unfiltered_hint, queries.joinToString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PanelMark(
    severity: Severity,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        StatusMark(severity, contentDescription = null, size = 16.dp)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PanelError(error: StackError) {
    val message = error.message()
    PanelMessage(severity = error.severity, title = message.title, explanation = message.explanation)
}

@Composable
private fun PanelMessage(
    severity: Severity,
    title: String,
    explanation: String? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize(),
    ) {
        StatusMark(severity, contentDescription = null, size = 28.dp)
        Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        if (explanation != null) {
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PanelLoading() {
    val description = stringResource(R.string.dashboards_panel_loading)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}
