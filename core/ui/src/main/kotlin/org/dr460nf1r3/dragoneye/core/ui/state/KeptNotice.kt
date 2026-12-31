package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.Instant

/** Above data that stays on the screen after a failed attempt. It has the reason, the age and what can help. */
@Composable
public fun KeptNotice(
    error: StackError,
    readAt: Instant?,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = error.message()
    NoticeCard(
        severity = Severity.WARNING,
        title = message.title,
        explanation = message.explanation,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
            readAt?.let { DataAge(DataTime(it, isOutdated = true), style = MaterialTheme.typography.bodyMedium) }
            ErrorAction(error = error, onRetry = onRetry, onSignIn = onSignIn)
        }
    }
}

/**
 * A change that the server did not get, or whose result nobody knows. The [title] names the change, for example "Star
 * not changed". Without [onRetry], the button of the change is next to the notice.
 */
@Composable
public fun RefusedWriteNotice(
    title: String,
    error: StackError,
    onRetry: (() -> Unit)?,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = error.refusedMessage(title)
    ErrorCard(
        error = error,
        onRetry = onRetry,
        onSignIn = onSignIn,
        modifier = modifier,
        title = message.title,
        explanation = message.explanation,
    )
}

/**
 * What a card or a snackbar says about a refused change. The [title] names the change, for example "Not acknowledged".
 * Without an answer nobody knows if the change was refused, so the title is then the one of the error.
 */
@Composable
@ReadOnlyComposable
public fun StackError.refusedMessage(title: String): StackErrorMessage {
    val message = message()
    return if (this == StackError.AnswerLost) {
        message
    } else {
        StackErrorMessage(
            title = title,
            explanation = stringResource(R.string.ui_nothing_changed, message.title, message.explanation),
        )
    }
}

/** The [refusedMessage] in one line for a snackbar. */
@Composable
@ReadOnlyComposable
public fun StackError.refusedText(title: String): String {
    val message = refusedMessage(title)
    return stringResource(R.string.ui_two_sentences, message.title, message.explanation)
}

/** False if another attempt cannot help the user, or if it could make the change a second time. */
public val StackError.isWriteRepeatable: Boolean
    get() = this != StackError.AnswerLost && this != StackError.SignedOut && this !is StackError.Forbidden

@PreviewLightDark
@Composable
private fun KeptNoticePreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        KeptNotice(
            error = StackError.NoNetwork(NetworkState.NONE),
            readAt = Instant.EPOCH,
            onRetry = {},
            onSignIn = {},
        )
    }
}
