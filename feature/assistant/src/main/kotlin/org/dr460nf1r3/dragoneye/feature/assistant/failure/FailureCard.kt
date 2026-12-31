package org.dr460nf1r3.dragoneye.feature.assistant.failure

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard

/** Why the model server gave no answer, and what the user can do about it. The [content] is for buttons. */
@Composable
internal fun FailureCard(
    failure: ModelFailure,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(failure.title),
        explanation = failure.explanation(),
        modifier = modifier,
        content = content,
    )
}
