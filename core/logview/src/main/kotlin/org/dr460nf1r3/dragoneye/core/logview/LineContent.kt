package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.logs.line.LineField
import org.dr460nf1r3.dragoneye.core.logs.line.fieldsOf
import org.dr460nf1r3.dragoneye.core.model.visibleText

private const val QUICK = 10_000

/** What the detail shows of the text of a line. */
@Immutable
internal data class LineContent(
    val parts: List<String>,
    val fields: List<LineField>,
)

/** The fields have their exact values, because the user can copy them. */
internal fun contentOf(text: String): LineContent =
    LineContent(parts = partsOf(visibleText(text)), fields = fieldsOf(text))

/** Null until the [threads] have read a long [text], because it would stop the main thread. */
@Composable
internal fun rememberContent(
    text: String,
    threads: CoroutineDispatcher = Dispatchers.Default,
): LineContent? {
    val content = remember(text) { mutableStateOf(if (text.length <= QUICK) contentOf(text) else null) }
    LaunchedEffect(content, threads) {
        if (content.value == null) content.value = withContext(threads) { contentOf(text) }
    }
    return content.value
}
