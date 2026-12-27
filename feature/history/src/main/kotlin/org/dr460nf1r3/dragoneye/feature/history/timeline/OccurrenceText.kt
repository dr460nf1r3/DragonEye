package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.feature.history.R

internal val AlertOccurrence.look: SeverityLook
    get() = SeverityLook.valueOf(toAlert().severity.name)

/** Null if the alert has no name, which Alertmanager permits. */
internal val AlertOccurrence.alertName: String?
    get() = labels["alertname"]?.ifEmpty { null }

@Composable
@ReadOnlyComposable
internal fun AlertOccurrence.shownName(): String = alertName ?: stringResource(R.string.history_unnamed)

// Only an alert knows the rules for the severity label.
private fun AlertOccurrence.toAlert() =
    Alert(
        fingerprint = fingerprint,
        labels = labels,
        annotations = annotations,
        state = AlertState.ACTIVE,
        receivers = emptyList(),
        startedAt = startedAt,
        silencedBy = emptyList(),
        generatorUrl = generatorUrl,
    )
