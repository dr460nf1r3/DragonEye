package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

/** The tags of a form, and the [text] of the one that the user writes. */
@Stable
internal class TagInput(
    val text: TextFieldState,
    private val chosen: MutableState<List<String>>,
) {
    val tags: List<String> get() = chosen.value

    fun add(tag: String) {
        chosen.value = (tags + tag.trim()).filter { it.isNotEmpty() }.distinct()
    }

    fun remove(tag: String) {
        chosen.value = tags - tag
    }

    /** Takes the text of the field too, because a user can save before the tag is a chip. */
    fun complete(): List<String> {
        add(text.text.toString())
        text.clearText()
        return tags
    }
}

@Composable
internal fun rememberTagInput(tags: StableList<String>): TagInput {
    val text = rememberTextFieldState()
    val chosen = rememberSaveable { mutableStateOf(tags.toList()) }
    return remember(text, chosen) { TagInput(text, chosen) }
}
