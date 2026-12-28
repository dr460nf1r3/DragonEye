package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.serverLine

/** One line that names an event: the title of an annotation, or else its text or its tags, or the name of an alert. */
@Composable
public fun ChartEvent.name(): String =
    when (this) {
        is ChartEvent.Annotation -> {
            val texts =
                listOf(title.orEmpty(), rememberPlainText(this).orEmpty().lineSequence().first(), tags.joinToString())
            texts.firstOrNull { it.isNotBlank() }?.let { serverLine(it) } ?: stringResource(R.string.chart_annotation)
        }

        is ChartEvent.AlertState -> {
            stringResource(if (isFiring) R.string.chart_firing else R.string.chart_pending, serverLine(name))
        }
    }

/**
 * The text of an [annotation] without its HTML. The parser of Android runs on another thread, so a text with HTML is
 * null for a moment.
 */
@Composable
public fun rememberPlainText(
    annotation: ChartEvent.Annotation,
    parser: CoroutineDispatcher = Dispatchers.Default,
): String? {
    var text by remember(annotation) { mutableStateOf(annotation.textWithoutHtml) }
    LaunchedEffect(annotation) {
        if (text == null) text = withContext(parser) { annotation.plainText }
    }
    return text
}
