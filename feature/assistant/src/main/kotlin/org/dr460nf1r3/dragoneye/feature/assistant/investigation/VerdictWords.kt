package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.visibleText
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.assistant.R

internal val InvestigationState.look: Severity
    get() =
        when (this) {
            InvestigationState.Waiting, is InvestigationState.Running -> Severity.NEUTRAL
            is InvestigationState.Failed -> Severity.WARNING
            is InvestigationState.Judged -> verdict.advice.look
        }

private val Verdict.Advice.look: Severity
    get() =
        when (this) {
            Verdict.Advice.STEP_IN -> Severity.CRITICAL
            Verdict.Advice.CAN_BE_SILENCED -> Severity.OK
            Verdict.Advice.NOT_CLEAR -> Severity.NEUTRAL
        }

@get:StringRes
internal val InvestigationState.title: Int
    get() =
        when (this) {
            InvestigationState.Waiting -> R.string.assistant_investigation_waiting
            is InvestigationState.Running -> R.string.assistant_investigation_running
            is InvestigationState.Failed -> R.string.assistant_investigation_failed
            is InvestigationState.Judged -> verdict.advice.title
        }

@get:StringRes
private val Verdict.Advice.title: Int
    get() =
        when (this) {
            Verdict.Advice.STEP_IN -> R.string.assistant_verdict_step_in
            Verdict.Advice.CAN_BE_SILENCED -> R.string.assistant_verdict_can_be_silenced
            Verdict.Advice.NOT_CLEAR -> R.string.assistant_verdict_not_clear
        }

/** The reason of the model, or what the app knows about the state. */
@Composable
@ReadOnlyComposable
internal fun InvestigationState.explanation(): String =
    when (this) {
        InvestigationState.Waiting -> stringResource(R.string.assistant_investigation_waiting_hint)
        is InvestigationState.Running -> stringResource(R.string.assistant_investigation_running_hint)
        is InvestigationState.Failed -> stringResource(problem.text)
        is InvestigationState.Judged -> verdict.reason?.let(::visibleText) ?: stringResource(verdict.advice.meaning)
    }

@get:StringRes
private val Verdict.Advice.meaning: Int
    get() =
        when (this) {
            Verdict.Advice.STEP_IN -> R.string.assistant_verdict_step_in_hint
            Verdict.Advice.CAN_BE_SILENCED -> R.string.assistant_verdict_can_be_silenced_hint
            Verdict.Advice.NOT_CLEAR -> R.string.assistant_verdict_not_clear_hint
        }

@get:StringRes
private val InvestigationProblem.text: Int
    get() =
        when (this) {
            InvestigationProblem.UNREACHABLE -> R.string.assistant_unreachable
            InvestigationProblem.KEY_REFUSED -> R.string.assistant_key_refused
            InvestigationProblem.LIMIT_REACHED -> R.string.assistant_limit
            InvestigationProblem.REFUSED -> R.string.assistant_refused_hint
            InvestigationProblem.TOOK_TOO_LONG -> R.string.assistant_investigation_too_long
            InvestigationProblem.TURNED_OFF -> R.string.assistant_investigation_turned_off
            InvestigationProblem.SERVER_FAILED -> R.string.assistant_server
        }

/** When the state started. Null if nobody knows it. */
@Composable
@ReadOnlyComposable
internal fun InvestigationState.timeText(time: ShownTime): String? =
    when (this) {
        InvestigationState.Waiting, is InvestigationState.Failed -> {
            null
        }

        is InvestigationState.Running -> {
            stringResource(R.string.assistant_investigation_since, time.moment(since))
        }

        is InvestigationState.Judged -> {
            stringResource(R.string.assistant_investigation_by, time.moment(at))
        }
    }
