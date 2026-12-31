package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.isList
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.AgeMark
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.StatusText
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingPanel
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.ZoneId

private val MARK_SIZE = 16.dp

/** Stands for the answer that a panel without a query does not have. */
internal val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

/** A text or a tile needs no answer of the server. */
internal val Panel.isStatic: Boolean get() = content is PanelContent.Text || content is PanelContent.Unsupported

/** Whether `core:diagram` draws the panel, and not `core:chart`. */
internal val Panel.isDiagram: Boolean get() = content is PanelContent.Diagram && !isStatic

/** The [absence] is null while the stack can still give a result. */
@Composable
internal fun PanelResultView(
    panel: Panel,
    result: PanelResult?,
    absence: PanelAbsence?,
    zone: ZoneId,
    onUseList: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    isErrorAbove: Boolean = false,
    chart: @Composable (PanelResult) -> Unit,
) {
    val answer = result?.answer
    val content = panel.content
    Box(modifier) {
        when {
            absence == PanelAbsence.CONFIDENTIAL -> {
                PanelMessage(Severity.NEUTRAL, stringResource(absence.text))
            }

            answer != null && content is PanelContent.Listing && content.isList -> {
                ListingPanel(content = content, answer = answer, zone = zone, isLarge = isLarge, onAction = onUseList)
            }

            panel.isStatic || answer != null -> {
                chart(result ?: PanelResult())
            }

            absence != null -> {
                PanelMessage(Severity.NEUTRAL, stringResource(absence.text))
            }

            result?.error != null -> {
                if (!isErrorAbove) PanelError(result.error)
            }

            else -> {
                PanelLoading()
            }
        }
    }
}

/**
 * Says that the last refresh failed, and from when the visible data is. A result that is [isOlder] than the others has
 * its age. A low card [isShort], so it only has a mark that a screen reader can say.
 */
@Composable
internal fun StaleMark(
    result: PanelResult?,
    zone: ZoneId,
    modifier: Modifier = Modifier,
    isOlder: Boolean = false,
    isShort: Boolean = false,
) {
    val answer = result?.answer
    val error = result?.error
    if (answer != null && error != null) {
        val time = timeText(zone).moment(answer.readAt)
        PanelMark(
            severity = error.severity,
            text = stringResource(R.string.dashboards_panel_stale, error.message().title, time),
            modifier = modifier,
            isShort = isShort,
        )
    } else if (answer != null && isOlder) {
        val time = DataTime(answer.readAt, isOutdated = true)
        if (isShort) AgeMark(time, modifier) else DataAge(time, modifier, MaterialTheme.typography.labelMedium)
    }
}

/** Says that the panel has more data than the filters of the user permit. With [hasDetails] it names the queries. */
@Composable
internal fun UnfilteredMark(
    result: PanelResult?,
    modifier: Modifier = Modifier,
    hasDetails: Boolean = false,
    isShort: Boolean = false,
) {
    val queries = result?.answer?.unfiltered.orEmpty()
    if (queries.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap), modifier = modifier) {
            PanelMark(Severity.WARNING, stringResource(R.string.dashboards_unfiltered), isShort = isShort)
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
    isShort: Boolean = false,
) {
    if (isShort) {
        StatusMark(severity = severity, contentDescription = text, modifier = modifier, size = MARK_SIZE)
    } else {
        StatusText(
            severity = severity,
            text = text,
            style = MaterialTheme.typography.labelMedium,
            markSize = MARK_SIZE,
            modifier = modifier,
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
private fun PanelLoading() {
    val description = stringResource(R.string.dashboards_panel_loading)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}
