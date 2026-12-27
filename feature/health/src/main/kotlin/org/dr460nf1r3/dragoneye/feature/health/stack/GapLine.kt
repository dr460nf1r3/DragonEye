package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.feature.health.R
import org.dr460nf1r3.dragoneye.feature.health.report.Fact
import org.dr460nf1r3.dragoneye.feature.health.report.Service
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceReport.Gap

/** Why the card of the [service] does not have some values. Only an error is loud. */
@Composable
internal fun GapLine(
    service: Service,
    gap: Gap,
    modifier: Modifier = Modifier,
) {
    when (val reading = gap.reading) {
        is Reading.Known, Reading.NotConfigured -> {
            return
        }

        is Reading.Failed -> {
            val message = reading.error.message()
            MarkedLine(
                fact = Fact(label = gap.titled(message.title), value = message.explanation),
                severity = reading.error.severity,
                modifier = modifier,
            )
        }

        is Reading.NotPermitted -> {
            QuietLine(
                title = gap.titled(stringResource(R.string.health_not_permitted)),
                explanation = reading.explanation(service),
                modifier = modifier,
            )
        }

        Reading.NotAvailable -> {
            QuietLine(
                title = gap.titled(stringResource(R.string.health_not_available)),
                explanation = stringResource(service.missing),
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun QuietLine(
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 16.dp).fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
@ReadOnlyComposable
private fun Gap.titled(title: String): String {
    val names = parts.map { stringResource(it.label) }
    return if (names.isEmpty()) title else stringResource(R.string.health_affected, title, names.joinToString())
}

// The relay has a token of its own, so the role of the user has no effect there.
@Composable
@ReadOnlyComposable
private fun Reading.NotPermitted.explanation(service: Service): String =
    if (service == Service.RELAY) {
        val refusal = reason ?: stringResource(R.string.health_relay_refused)
        stringResource(R.string.health_relay_token, refusal.removeSuffix("."))
    } else {
        reason ?: stringResource(R.string.health_not_permitted_hint)
    }

@get:StringRes
private val Service.missing: Int
    get() =
        when (this) {
            Service.ALERTMANAGER -> R.string.health_not_scraped
            Service.RELAY -> R.string.health_relay_old
            Service.GRAFANA, Service.PROMETHEUS -> R.string.health_not_given
        }
