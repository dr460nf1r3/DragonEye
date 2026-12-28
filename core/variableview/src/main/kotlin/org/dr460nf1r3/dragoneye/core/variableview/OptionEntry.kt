package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** One row in the list of the options. */
@Immutable
internal sealed interface OptionEntry {
    data object All : OptionEntry

    data object OtherValue : OptionEntry

    data class Option(
        val option: VariableOption,
    ) : OptionEntry

    data class NewValue(
        val option: VariableOption,
    ) : OptionEntry
}

/** The texts are the values too. */
internal fun List<String>.toOptions(): StableList<VariableOption> =
    StableList(map { VariableOption(text = it, value = it) })
