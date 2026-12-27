package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.R

private const val SHOWN_ALERTS = 3

/** Says what the silence covers now, before the user saves it. */
@Composable
internal fun MatchedAlertsCard(
    matched: MatchedAlerts,
    actions: SilenceFormActions,
    modifier: Modifier = Modifier,
) {
    if (matched is MatchedAlerts.Failed) {
        ErrorCard(
            error = matched.error,
            onSignIn = actions.onSignIn,
            modifier = modifier,
            onRetry = actions.onRetry,
        )
        return
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        val spacing = MaterialTheme.spacing
        CardColumn(gap = spacing.itemGap) {
            Text(
                text = matched.summary(),
                style = MaterialTheme.typography.titleLargeEmphasized,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (matched is MatchedAlerts.Found) Alerts(matched, actions.onOpenAlert)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun MatchedAlerts.summary(): String =
    when (this) {
        MatchedAlerts.Loading, is MatchedAlerts.Failed -> {
            stringResource(R.string.silences_matched_loading)
        }

        MatchedAlerts.NoMatchers -> {
            stringResource(R.string.silences_matched_incomplete)
        }

        is MatchedAlerts.Found -> {
            if (alerts.isEmpty()) {
                stringResource(R.string.silences_matches_none)
            } else {
                pluralStringResource(id = R.plurals.silences_matched, count = alerts.size, alerts.size)
            }
        }
    }

@Composable
private fun Alerts(
    matched: MatchedAlerts.Found,
    onOpen: (Fingerprint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val alerts = matched.alerts
    Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        if (alerts.isEmpty()) Text(stringResource(R.string.silences_matches_none_hint))
        alerts.take(SHOWN_ALERTS).forEach { alert -> AlertRow(alert, onOpen = { onOpen(alert.fingerprint) }) }
        val more = alerts.size - SHOWN_ALERTS
        if (more > 0) Text(pluralStringResource(id = R.plurals.silences_more, count = more, more))
    }
}

@Composable
private fun AlertRow(
    alert: Alert,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap, Alignment.CenterVertically),
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .heightIn(min = 48.dp),
    ) {
        Text(
            text = shownAlertName(alert.name),
            style = MaterialTheme.typography.bodyLarge,
        )
        LabelChips(Labels(alert.labels - NAME_LABEL))
    }
}
