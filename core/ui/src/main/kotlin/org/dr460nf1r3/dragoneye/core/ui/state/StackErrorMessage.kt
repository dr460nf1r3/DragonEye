package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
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

            StackError.LocalNetworkBlocked -> Severity.WARNING

            StackError.Unreachable,
            StackError.UntrustedCertificate,
            StackError.NotFound,
            is StackError.RedirectedToLogin,
            is StackError.Forbidden,
            is StackError.Server,
            is StackError.QueryFailed,
            StackError.StorageFailed,
            is StackError.Malformed,
            -> Severity.CRITICAL
        }

@Composable
public fun StackError.message(): StackErrorMessage =
    when (this) {
        StackError.Unreachable -> {
            message(title = R.string.ui_unreachable, explanation = R.string.ui_unreachable_hint)
        }

        StackError.LocalNetworkBlocked -> {
            message(title = R.string.ui_local_network, explanation = R.string.ui_local_network_hint)
        }

        StackError.UntrustedCertificate -> {
            message(title = R.string.ui_certificate, explanation = R.string.ui_certificate_hint)
        }

        StackError.SignedOut -> {
            message(title = R.string.ui_signed_out, explanation = R.string.ui_signed_out_hint)
        }

        is StackError.RedirectedToLogin -> {
            message(title = R.string.ui_redirected, explanation = stringResource(R.string.ui_redirected_hint, host))
        }

        is StackError.Forbidden -> {
            message(title = R.string.ui_forbidden, explanation = explanation())
        }

        StackError.NotFound -> {
            message(title = R.string.ui_not_found, explanation = R.string.ui_not_found_hint)
        }

        is StackError.Server -> {
            message(
                title = R.string.ui_server,
                explanation = stringResource(R.string.ui_server_hint, status, message.orEmpty()).trim(),
            )
        }

        is StackError.QueryFailed -> {
            StackErrorMessage(title = stringResource(R.string.ui_query), explanation = message)
        }

        StackError.StorageFailed -> {
            message(title = R.string.ui_storage, explanation = R.string.ui_storage_hint)
        }

        is StackError.Malformed -> {
            message(title = R.string.ui_malformed, explanation = stringResource(R.string.ui_malformed_hint, detail))
        }
    }

@Composable
@ReadOnlyComposable
private fun StackError.Forbidden.explanation(): String = reason ?: stringResource(R.string.ui_forbidden_hint)

@Composable
private fun message(
    title: Int,
    explanation: Int,
): StackErrorMessage = message(title = title, explanation = stringResource(explanation))

@Composable
private fun message(
    title: Int,
    explanation: String,
): StackErrorMessage = StackErrorMessage(title = stringResource(title), explanation = explanation)
