package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.status.HeroCard
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** The result of an investigation or its state, in its colours. The [content] is below the text. */
@Composable
internal fun VerdictCard(
    state: InvestigationState,
    time: ShownTime,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    HeroCard(
        container = MaterialTheme.colorScheme.containerOf(state.look),
        title = stringResource(state.title),
        hint = state.timeText(time),
        mark = { size ->
            if (state is InvestigationState.Running) {
                LoadingIndicator(Modifier.size(size))
            } else {
                StatusMark(state.look, contentDescription = null, size = size)
            }
        },
        modifier = modifier,
        titleStyle = MaterialTheme.typography.headlineSmallEmphasized,
    ) {
        Text(state.explanation(), style = MaterialTheme.typography.bodyLarge)
        content?.invoke()
    }
}

/** The [VerdictCard] in one line, while the user reads the answers below it. A touch opens the card again. */
@Composable
internal fun VerdictLine(
    state: InvestigationState,
    alerts: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = MaterialTheme.colorScheme.containerOf(state.look)
    val closed = stringResource(Common.string.ui_closed)
    ListRow(
        onClick = onOpen,
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = container.color,
                contentColor = container.onColor,
                trailingContentColor = container.onColor,
            ),
        leadingContent = { StatusMark(state.look, contentDescription = null) },
        trailingContent = { Icon(painterResource(Common.drawable.ui_expand), contentDescription = null) },
        modifier = modifier.semantics { stateDescription = closed },
    ) {
        Text(
            text = stringResource(R.string.assistant_two_parts, stringResource(state.title), alerts),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}
