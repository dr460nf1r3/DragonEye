package org.dr460nf1r3.dragoneye.feature.assistant.chat.turn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.markdown.CodeText
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ShownTurn
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** Opens a query of an answer in the app. A block of code that is no query has no button. */
@Composable
internal fun QueryButton(
    code: CodeText,
    shown: ShownTurn,
    onOpen: (StepTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = remember(code, shown.sources) { targetOf(code, shown.sources) } ?: return
    val text = if (target is StepTarget.Logs) R.string.assistant_chat_show_logs else R.string.assistant_chat_show_query
    val icon = if (target is StepTarget.Logs) Common.drawable.ui_log else Common.drawable.ui_query
    SecondButton(text = stringResource(text), onClick = { onOpen(target) }, modifier = modifier, icon = icon)
}

/** The request with the same query has its period. Otherwise the language that the model wrote decides. */
internal fun targetOf(
    code: CodeText,
    sources: List<ToolStep>,
): StepTarget? {
    val query = code.text.trim()
    val read =
        sources.find { it.query.trim() == query && (it.target is StepTarget.Console || it.target is StepTarget.Logs) }
    return read?.target
        ?: QueryLanguage.entries.find { it.name.equals(code.language, ignoreCase = true) }?.targetFor(query)
}

private fun QueryLanguage.targetFor(query: String): StepTarget? {
    val console = ConsoleQuery(expression = query, mode = ConsoleQuery.Mode.GRAPH, language = this)
    return when {
        query.isEmpty() -> null
        console.isForLines -> StepTarget.Logs(query, console.window)
        else -> StepTarget.Console(console)
    }
}
