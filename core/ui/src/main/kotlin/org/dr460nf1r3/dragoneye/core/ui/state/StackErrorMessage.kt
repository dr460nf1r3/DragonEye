package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.ui.R

/** What happened, and what the user can do about it. */
@Immutable
public data class StackErrorMessage(
    val title: String,
    val explanation: String,
)

/** An error that the user can solve with one tap is not critical. */
public val StackError.severity: Severity
    get() =
        when (this) {
            StackError.SignedOut -> Severity.INFO

            StackError.AlreadyRequested,
            StackError.AnswerLost,
            StackError.LocalNetworkBlocked,
            is StackError.NoNetwork,
            is StackError.ValueRefused,
            -> Severity.WARNING

            StackError.Unreachable,
            StackError.UntrustedCertificate,
            StackError.NotFound,
            is StackError.RedirectedToLogin,
            is StackError.Forbidden,
            is StackError.Server,
            is StackError.NoResult,
            StackError.StorageFailed,
            StackError.AnswerTooLarge,
            is StackError.Malformed,
            -> Severity.CRITICAL
        }

/** The title of [message] for a place without a screen, such as a notification. It has no address and no answer. */
@get:StringRes
public val StackError.title: Int
    get() =
        when (this) {
            StackError.Unreachable -> R.string.ui_unreachable
            is StackError.NoNetwork -> reason.title
            StackError.AnswerLost -> R.string.ui_answer_lost
            StackError.AlreadyRequested -> R.string.ui_already_requested
            StackError.LocalNetworkBlocked -> R.string.ui_local_network
            StackError.UntrustedCertificate -> R.string.ui_certificate
            StackError.SignedOut -> R.string.ui_signed_out
            is StackError.RedirectedToLogin -> R.string.ui_redirected
            is StackError.Forbidden -> R.string.ui_forbidden
            StackError.NotFound -> R.string.ui_not_found
            is StackError.Server -> R.string.ui_server
            is StackError.NoResult -> noResultTitle
            StackError.StorageFailed -> R.string.ui_storage
            StackError.AnswerTooLarge -> R.string.ui_too_large
            is StackError.Malformed -> R.string.ui_malformed
        }

@get:StringRes
private val StackError.NoResult.noResultTitle: Int
    get() =
        when (this) {
            is StackError.QueryFailed -> R.string.ui_query
            is StackError.ValueRefused -> R.string.ui_value_refused
            is StackError.VariableCycle -> R.string.ui_variable_cycle
            StackError.TextTooLong -> R.string.ui_text_too_long
            is StackError.RegexRefused -> R.string.ui_regex
            is StackError.TransformationFailed -> R.string.ui_transformation
            is StackError.TransformationsMissing -> R.string.ui_missing_transformation
            is StackError.TooManyRows -> R.string.ui_too_many_rows
            is StackError.SeveralValues -> R.string.ui_several_values
            is StackError.SharedResultMissing -> R.string.ui_shared_result
            StackError.CalculationFailed -> R.string.ui_calculation_failed
        }

@Composable
@ReadOnlyComposable
public fun StackError.message(): StackErrorMessage =
    StackErrorMessage(title = stringResource(title), explanation = explanation())

@Composable
@ReadOnlyComposable
private fun StackError.explanation(): String =
    when (this) {
        is StackError.NoNetwork -> stringResource(reason.hint)
        StackError.Unreachable, StackError.LocalNetworkBlocked -> stringResource(unreachableHint)
        StackError.AnswerLost, StackError.AlreadyRequested -> stringResource(uncertainHint)
        StackError.UntrustedCertificate, StackError.SignedOut -> stringResource(distrustHint)
        is StackError.RedirectedToLogin -> stringResource(R.string.ui_redirected_hint, host)
        is StackError.Forbidden -> explanation()
        StackError.NotFound -> stringResource(R.string.ui_not_found_hint)
        is StackError.Server -> stringResource(R.string.ui_server_hint, status, visibleStart(message.orEmpty())).trim()
        is StackError.NoResult -> explanation()
        StackError.StorageFailed, StackError.AnswerTooLarge -> noPlace(isAnswer = this == StackError.AnswerTooLarge)
        is StackError.Malformed -> stringResource(R.string.ui_malformed_hint, visibleStart(detail))
    }

@get:StringRes
private val StackError.unreachableHint: Int
    get() =
        if (this == StackError.LocalNetworkBlocked) R.string.ui_local_network_hint else R.string.ui_unreachable_hint

// The user has to check if the change is made.
@get:StringRes
private val StackError.uncertainHint: Int
    get() =
        if (this == StackError.AlreadyRequested) R.string.ui_already_requested_hint else R.string.ui_answer_lost_hint

// The phone does not trust the server, or the server does not trust the user.
@get:StringRes
private val StackError.distrustHint: Int
    get() = if (this == StackError.SignedOut) R.string.ui_signed_out_hint else R.string.ui_certificate_hint

@Composable
@ReadOnlyComposable
private fun noPlace(isAnswer: Boolean): String =
    stringResource(if (isAnswer) R.string.ui_too_large_hint else R.string.ui_storage_hint)

@Composable
@ReadOnlyComposable
private fun StackError.Forbidden.explanation(): String =
    reason?.let(::visibleStart) ?: stringResource(R.string.ui_forbidden_hint)

@Composable
@ReadOnlyComposable
private fun StackError.NoResult.explanation(): String =
    when (this) {
        is StackError.QueryFailed -> {
            visibleStart(message)
        }

        is StackError.ValueRefused -> {
            stringResource(R.string.ui_value_refused_hint, variables.joinToString())
        }

        is StackError.VariableCycle -> {
            stringResource(R.string.ui_variable_cycle_hint, variables.joinToString())
        }

        StackError.TextTooLong -> {
            stringResource(R.string.ui_text_too_long_hint)
        }

        is StackError.RegexRefused -> {
            stringResource(hint, visibleStart(expression))
        }

        is StackError.TransformationFailed -> {
            stringResource(R.string.ui_transformation_hint, visibleStart(id), visibleStart(reason.orEmpty()))
                .trim()
        }

        is StackError.TransformationsMissing -> {
            stringResource(R.string.ui_missing_transformation_hint, visibleStart(ids.joinToString()))
        }

        is StackError.TooManyRows -> {
            stringResource(R.string.ui_too_many_rows_hint, limit)
        }

        is StackError.SeveralValues -> {
            stringResource(R.string.ui_several_values_hint, visibleStart(variable))
        }

        is StackError.SharedResultMissing -> {
            stringResource(reason.hint)
        }

        StackError.CalculationFailed -> {
            stringResource(R.string.ui_calculation_failed_hint)
        }
    }

@get:StringRes
private val StackError.RegexRefused.hint: Int
    get() = if (isSlow) R.string.ui_slow_regex_hint else R.string.ui_regex_hint

@get:StringRes
private val StackError.SharedResultMissing.Reason.hint: Int
    get() =
        when (this) {
            StackError.SharedResultMissing.Reason.NO_PANEL -> R.string.ui_shared_result_no_panel
            StackError.SharedResultMissing.Reason.CIRCLE -> R.string.ui_shared_result_circle
            StackError.SharedResultMissing.Reason.TOO_MANY -> R.string.ui_shared_result_too_many
        }
