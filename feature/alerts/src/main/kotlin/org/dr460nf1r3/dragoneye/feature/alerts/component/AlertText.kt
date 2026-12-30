package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.SEVERITY_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R

/** The labels that make the alert different from the other alerts below the same heading. */
internal fun Alert.ownLabels(shared: Collection<String>): String =
    labels
        .filterKeys { it != NAME_LABEL && it != SEVERITY_LABEL && it !in shared }
        .entries
        .joinToString(separator = " · ") { (name, value) -> "$name: $value" }

/** The silence that keeps the alert quiet after the other ones ended. */
internal fun Collection<Silence>.longest(): Silence? = maxByOrNull(Silence::end)

/** Why nobody gets a notification. Null for an active alert. */
@Composable
@ReadOnlyComposable
internal fun Alert.quietReason(
    silence: Silence?,
    time: ShownTime,
): String? =
    when (state) {
        AlertState.ACTIVE, AlertState.UNPROCESSED -> null
        AlertState.SILENCED -> silence?.text(time) ?: stringResource(R.string.alerts_silenced)
        AlertState.INHIBITED -> stringResource(R.string.alerts_inhibited_by)
        AlertState.MUTED -> stringResource(R.string.alerts_muted)
    }

/** Nobody knows if an alert of a stale list still fires, so it has a start and no duration. */
@Composable
@ReadOnlyComposable
internal fun Alert.startText(
    time: ShownTime,
    isStale: Boolean,
): String =
    if (isStale) {
        stringResource(R.string.alerts_started, time.moment(startedAt))
    } else {
        time.age(startedAt, AgePosition.START)
    }

@Composable
@ReadOnlyComposable
internal fun Silence.text(time: ShownTime): String {
    val text = if (isAcknowledgement) R.string.alerts_acknowledged_by else R.string.alerts_silenced_by
    return stringResource(text, creator, time.moment(end))
}
