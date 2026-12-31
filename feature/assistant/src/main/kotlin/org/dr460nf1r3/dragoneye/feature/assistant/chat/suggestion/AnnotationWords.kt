package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.assistant.R

@Composable
@ReadOnlyComposable
internal fun newAnnotation(values: AnnotationDraft): List<SuggestedValue> =
    listOf(
        value(R.string.assistant_chat_value_model_text, wholeText(values.text)),
        value(R.string.assistant_chat_value_model_tags, values.tagText()),
        time(values),
    )

@Composable
@ReadOnlyComposable
internal fun changedAnnotation(
    before: AnnotationDraft,
    after: AnnotationDraft,
): List<SuggestedValue> {
    val old = oldAnnotation(before)
    val new = newAnnotation(after)
    val unchanged = listOf(before.text == after.text, before.tags == after.tags, time(before) == time(after))
    return new.mapIndexed { index, value -> if (unchanged[index]) old[index] else value.copy(before = old[index].text) }
}

@Composable
@ReadOnlyComposable
internal fun oldAnnotation(values: AnnotationDraft): List<SuggestedValue> =
    listOf(
        value(R.string.assistant_chat_value_text, wholeText(values.text)),
        value(R.string.assistant_chat_value_tags, values.tagText()),
        time(values),
    )

@Composable
@ReadOnlyComposable
private fun AnnotationDraft.tagText(): String =
    if (tags.isEmpty()) {
        stringResource(R.string.assistant_chat_value_none)
    } else {
        tags
            .joinToString(transform = ::wholeName)
    }

@Composable
@ReadOnlyComposable
private fun time(values: AnnotationDraft): SuggestedValue {
    val time = timeText()
    val start = time.moment(values.start)
    val text =
        values.end?.let { stringResource(R.string.assistant_chat_value_period, start, time.moment(it)) } ?: start
    return value(R.string.assistant_chat_value_time, text)
}
