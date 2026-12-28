package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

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

            StackError.AnswerLost, StackError.LocalNetworkBlocked, is StackError.NoNetwork -> Severity.WARNING

            StackError.Unreachable,
            StackError.UntrustedCertificate,
            StackError.NotFound,
            is StackError.RedirectedToLogin,
            is StackError.Forbidden,
            is StackError.Server,
            is StackError.QueryFailed,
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
            StackError.LocalNetworkBlocked -> R.string.ui_local_network
            StackError.UntrustedCertificate -> R.string.ui_certificate
            StackError.SignedOut -> R.string.ui_signed_out
            is StackError.RedirectedToLogin -> R.string.ui_redirected
            is StackError.Forbidden -> R.string.ui_forbidden
            StackError.NotFound -> R.string.ui_not_found
            is StackError.Server -> R.string.ui_server
            is StackError.QueryFailed -> R.string.ui_query
            StackError.StorageFailed -> R.string.ui_storage
            StackError.AnswerTooLarge -> R.string.ui_too_large
            is StackError.Malformed -> R.string.ui_malformed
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
        StackError.Unreachable, StackError.AnswerLost, StackError.LocalNetworkBlocked -> stringResource(noAnswerHint)
        StackError.UntrustedCertificate -> stringResource(R.string.ui_certificate_hint)
        StackError.SignedOut -> stringResource(R.string.ui_signed_out_hint)
        is StackError.RedirectedToLogin -> stringResource(R.string.ui_redirected_hint, host)
        is StackError.Forbidden -> explanation()
        StackError.NotFound -> stringResource(R.string.ui_not_found_hint)
        is StackError.Server -> stringResource(R.string.ui_server_hint, status, visibleStart(message.orEmpty())).trim()
        is StackError.QueryFailed -> visibleStart(message)
        StackError.StorageFailed, StackError.AnswerTooLarge -> noPlace(isAnswer = this == StackError.AnswerTooLarge)
        is StackError.Malformed -> stringResource(R.string.ui_malformed_hint, visibleStart(detail))
    }

@get:StringRes
private val StackError.noAnswerHint: Int
    get() =
        when {
            this == StackError.AnswerLost -> R.string.ui_answer_lost_hint
            this == StackError.LocalNetworkBlocked -> R.string.ui_local_network_hint
            else -> R.string.ui_unreachable_hint
        }

@Composable
@ReadOnlyComposable
private fun noPlace(isAnswer: Boolean): String =
    stringResource(if (isAnswer) R.string.ui_too_large_hint else R.string.ui_storage_hint)

@Composable
@ReadOnlyComposable
private fun StackError.Forbidden.explanation(): String =
    reason?.let(::visibleStart) ?: stringResource(R.string.ui_forbidden_hint)
