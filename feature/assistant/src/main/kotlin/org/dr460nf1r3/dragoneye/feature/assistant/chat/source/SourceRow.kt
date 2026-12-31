package org.dr460nf1r3.dragoneye.feature.assistant.chat.source

import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.model.visibleWhole
import org.dr460nf1r3.dragoneye.core.ui.choice.InfoRow
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow

/** One request with its result. A tap opens the screen with the same content. */
@Composable
internal fun SourceRow(
    step: ToolStep,
    shapes: ListItemShapes,
    onOpen: (StepTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tool = stringResource(step.tool.title)
    val name = step.shownQuery ?: tool
    val parts = listOfNotNull(tool.takeIf { it != name }, step.source?.let(::visibleName), step.state.text())
    val hint = parts.joinToString(" · ")
    val target = step.target
    if (target == null) {
        InfoRow(name = name, hint = hint, modifier = modifier, shapes = shapes)
    } else {
        ListRow(
            onClick = { onOpen(target) },
            modifier = modifier,
            shapes = shapes,
            supportingContent = { Text(hint) },
        ) { Text(name) }
    }
}

// A free query can write, so nothing of it can be missing.
private val ToolStep.shownQuery: String?
    get() =
        when {
            query.isBlank() -> null
            source == null -> visibleQuery(query)
            else -> visibleWhole(query)
        }
