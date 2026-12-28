package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import java.time.Duration
import java.time.Instant

private val FIRST_LENGTH = Duration.ofMinutes(15)

/** What the user writes in the form. It survives a turn of the phone. */
@Stable
internal class AnnotationInput(
    val text: TextFieldState,
    val tags: TagInput,
    startMillis: MutableLongState,
    endMillis: MutableState<Long?>,
    checked: MutableState<Boolean>,
) {
    private var startMillis by startMillis
    private var endMillis by endMillis
    private var isChecked by checked

    var start: Instant
        get() = Instant.ofEpochMilli(startMillis)
        set(value) {
            startMillis = value.toEpochMilli()
        }

    /** Null for a point in time. */
    var end: Instant?
        get() = endMillis?.let(Instant::ofEpochMilli)
        set(value) {
            endMillis = value?.toEpochMilli()
        }

    val isWrongOrder: Boolean get() = end?.isBefore(start) == true

    /** Only after the first attempt to save, because an empty form is not wrong yet. */
    val isTextMissing: Boolean get() = isChecked && text.text.isBlank()

    fun setRange(isRange: Boolean) {
        end = if (isRange) start + FIRST_LENGTH else null
    }

    /** Null if something is missing or wrong. */
    fun complete(): AnnotationDraft? {
        isChecked = true
        val draft =
            AnnotationDraft(text = text.text.toString().trim(), tags = tags.complete(), start = start, end = end)
        return draft.takeUnless { isTextMissing || isWrongOrder }
    }
}

/** The app does not save the sheet, so the saved input can be the one of another [form]. */
@Composable
internal fun rememberAnnotationInput(form: EventSheet.Form): AnnotationInput =
    key(form.id, form.draft) { rememberAnnotationInput(form.draft) }

@Composable
private fun rememberAnnotationInput(draft: AnnotationDraft): AnnotationInput {
    val text = rememberTextFieldState(draft.text)
    val tags = rememberTagInput(StableList(draft.tags))
    val start = rememberSaveable { mutableLongStateOf(draft.start.toEpochMilli()) }
    val end = rememberSaveable { mutableStateOf(draft.end?.toEpochMilli()) }
    val checked = rememberSaveable { mutableStateOf(false) }
    return remember(text, tags, start, end, checked) {
        AnnotationInput(text = text, tags = tags, startMillis = start, endMillis = end, checked = checked)
    }
}
