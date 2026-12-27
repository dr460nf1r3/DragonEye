package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R

internal const val NAME_LABEL = "alertname"
private const val SEVERITY_LABEL = "severity"

internal val Alert.name: String
    @Composable
    @ReadOnlyComposable
    get() = labels[NAME_LABEL] ?: stringResource(R.string.alerts_unnamed)

/** The text that the author of the rule wrote for people. */
internal val Alert.summary: String?
    get() = listOf("summary", "description", "message").firstNotNullOfOrNull(annotations::get)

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

@Composable
@ReadOnlyComposable
internal fun Silence.text(time: ShownTime): String {
    val text = if (isAcknowledgement) R.string.alerts_acknowledged_by else R.string.alerts_silenced_by
    return stringResource(text, creator, time.moment(end))
}
