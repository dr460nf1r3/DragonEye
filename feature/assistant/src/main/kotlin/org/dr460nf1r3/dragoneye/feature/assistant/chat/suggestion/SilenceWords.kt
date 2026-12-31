package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.assistant.R
import java.time.Duration

@Composable
@ReadOnlyComposable
internal fun SuggestedAction.SavesSilence.newSilence(minutes: Long): List<SuggestedValue> =
    listOf(
        shownMatchers(),
        value(R.string.assistant_chat_value_duration, lengthOf(minutes)),
        modelComment(comment),
    )

@Composable
@ReadOnlyComposable
internal fun SuggestedAction.ChangeSilence.changedSilence(): List<SuggestedValue> {
    val end = timeText().moment(before.end)
    val until = stringResource(R.string.assistant_chat_value_until, end)
    val length = minutes
    return listOf(
        shownMatchers().copy(before = before.matchers.line().takeIf { before.matchers != matchers }),
        if (length == null) {
            value(R.string.assistant_chat_value_end, end)
        } else {
            value(R.string.assistant_chat_value_duration, lengthOf(length)).copy(before = until)
        },
        if (comment == before.comment) {
            comment(comment)
        } else {
            modelComment(comment).copy(before = wholeText(before.comment))
        },
    )
}

@Composable
@ReadOnlyComposable
internal fun SuggestedAction.ExtendSilence.longerSilence(): List<SuggestedValue> {
    val time = timeText()
    val end =
        SuggestedValue(
            name = stringResource(R.string.assistant_chat_value_end),
            text = time.moment(before.end + Duration.ofMinutes(minutes)),
            before = time.moment(before.end),
        )
    return listOf(shownMatchers(), end, comment(comment))
}

@Composable
@ReadOnlyComposable
internal fun oldSilence(silence: Silence): List<SuggestedValue> =
    listOf(
        value(R.string.assistant_chat_value_matchers, "").copy(matchers = silence.matchers),
        value(R.string.assistant_chat_value_end, timeText().moment(silence.end)),
        comment(silence.comment),
    )

@Composable
@ReadOnlyComposable
private fun SuggestedAction.SavesSilence.shownMatchers() =
    value(R.string.assistant_chat_value_matchers, "").copy(matchers = matchers)

@Composable
@ReadOnlyComposable
private fun comment(text: String) = value(R.string.assistant_chat_value_comment, wholeText(text))

@Composable
@ReadOnlyComposable
private fun modelComment(text: String) = value(R.string.assistant_chat_value_model_comment, wholeText(text))

@Composable
@ReadOnlyComposable
private fun lengthOf(minutes: Long): String = timeText().duration(Duration.ofMinutes(minutes))
