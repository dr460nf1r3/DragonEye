package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The [line] of a list that the user reads. The [key] marks it in the list. */
@Stable
public class OpenLine internal constructor(
    private val chosen: MutableState<String?>,
    public val line: LogLine?,
) {
    public val key: String? get() = chosen.value

    public fun show(line: KeyedLine) {
        chosen.value = line.key
    }

    public fun close() {
        chosen.value = null
    }
}

/**
 * The line stays open until the user closes it, also when the next [lines] come without it. After a restart, a line
 * that is not in the first lines is closed, so a later list does not open it by itself. The [lines] are null until
 * there is an answer.
 */
@Composable
public fun rememberOpenLine(lines: StableList<KeyedLine>?): OpenLine {
    val chosen = rememberSaveable { mutableStateOf<String?>(null) }
    val key = chosen.value
    val line = remember(key, lines == null) { lines?.find { it.key == key }?.line }
    val isGone = key != null && lines != null && line == null
    SideEffect(isGone) { if (isGone) chosen.value = null }
    return remember(chosen, line) { OpenLine(chosen, line) }
}
