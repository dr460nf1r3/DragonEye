package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.limited

private const val LONGEST_MESSAGE = 1_000

/** The error in English for the model, so it can try something else or tell the user what is missing. */
internal fun StackError.forModel(): String =
    when (this) {
        is StackError.NoResult -> forModel()
        is StackError.Server -> "The server answers with the status $status. ${message.shortened()}".trim()
        is StackError.Forbidden -> "The user of this app has no permission for it. ${reason.shortened()}".trim()
        is StackError.Malformed -> "The answer of the server is not readable. ${detail.shortened()}".trim()
        StackError.NotFound -> "It does not exist, or the server does not have it."
        StackError.SignedOut, is StackError.RedirectedToLogin -> "The user is signed out and must sign in again."
        StackError.AnswerTooLarge -> "The answer is too large for the phone. Ask for less."
        StackError.StorageFailed -> "The phone cannot write the file."
        StackError.AnswerLost, StackError.AlreadyRequested -> changeText(isSent = this == StackError.AnswerLost)
        StackError.UntrustedCertificate -> "The phone does not trust the certificate of the server."
        StackError.Unreachable, StackError.LocalNetworkBlocked, is StackError.NoNetwork -> "The server is unreachable."
    }

private fun changeText(isSent: Boolean): String =
    if (isSent) {
        "Nobody knows if the change was made, because the answer was lost."
    } else {
        "The same change was requested before, so the app sent nothing."
    }

private fun StackError.NoResult.forModel(): String =
    when (this) {
        is StackError.QueryFailed -> {
            "The query failed: ${message.shortened()}"
        }

        is StackError.ValueRefused -> {
            "The dashboard does not offer the value of ${variables.joinToString()}, so the app sent no query."
        }

        is StackError.TooManyRows -> {
            "The result has more than $limit rows."
        }

        is StackError.TransformationFailed,
        is StackError.TransformationsMissing,
        is StackError.RegexRefused,
        is StackError.SeveralValues,
        is StackError.SharedResultMissing,
        is StackError.VariableCycle,
        StackError.TextTooLong,
        StackError.CalculationFailed,
        -> {
            "The app cannot calculate this panel."
        }
    }

private fun String?.shortened(): String = limited(orEmpty(), LONGEST_MESSAGE)
