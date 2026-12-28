package org.dr460nf1r3.dragoneye.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity

/** Why the phone did not do what the user wanted. The button for the next attempt is still on the screen. */
@Composable
internal fun ProblemCard(
    error: StackError,
    modifier: Modifier = Modifier,
) {
    val message = error.message()
    NoticeCard(
        severity = error.severity,
        title = message.title,
        explanation = message.explanation,
        modifier = modifier,
    )
}
