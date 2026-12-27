package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.query.R

internal val Rule.State.mark: Severity
    get() =
        when (this) {
            Rule.State.FIRING -> Severity.CRITICAL
            Rule.State.PENDING -> Severity.WARNING
            Rule.State.INACTIVE -> Severity.OK
        }

@get:StringRes
internal val Rule.State.label: Int
    get() =
        when (this) {
            Rule.State.FIRING -> R.string.rules_firing
            Rule.State.PENDING -> R.string.rules_pending
            Rule.State.INACTIVE -> R.string.rules_inactive
        }

internal val Rule.Health.mark: Severity
    get() =
        when (this) {
            Rule.Health.OK -> Severity.OK
            Rule.Health.ERROR -> Severity.CRITICAL
            Rule.Health.UNKNOWN -> Severity.NEUTRAL
        }

/** A rule that Prometheus cannot evaluate or did not evaluate yet says nothing about the stack. */
internal val Rule.mark: Severity
    get() =
        when (this) {
            is Rule.Alerting if evaluation.health == Rule.Health.OK -> state.mark
            is Rule.Alerting, is Rule.Recording -> evaluation.health.mark
        }

/** The state, and what tells two rules with the same name apart. */
@Composable
@ReadOnlyComposable
internal fun Rule.stateText(): String =
    listOfNotNull(
        when (evaluation.health) {
            Rule.Health.OK -> null
            Rule.Health.ERROR -> stringResource(R.string.rules_evaluation_failed)
            Rule.Health.UNKNOWN -> stringResource(R.string.rules_not_evaluated)
        },
        when (this) {
            is Rule.Alerting -> stringResource(state.label)
            is Rule.Recording -> stringResource(R.string.rules_recording)
        },
        labels["severity"],
        (this as? Rule.Alerting)?.alerts?.size?.takeIf { it > 0 }?.let { count ->
            pluralStringResource(R.plurals.rules_active_alerts, count, count)
        },
    ).joinToString(" · ")
