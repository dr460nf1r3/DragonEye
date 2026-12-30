package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.SummaryButton
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

// A space of the font grows with the text, and a role of the spacing does not.
private const val SPACE = "\u00A0"

/**
 * The most important value of the [variables] and the number of the others. It opens the list of all of them, or the
 * options if there is only one. The [section] is null for the variables of the whole dashboard. If the user can only
 * read them, for example in a snapshot, the button always opens the list.
 */
@Composable
public fun VariableButton(
    variables: StableList<ResolvedVariable>,
    onOpen: (VariablePage) -> Unit,
    modifier: Modifier = Modifier,
    section: SectionKey? = null,
    isReadOnly: Boolean = false,
) {
    val summary = variables.summary() ?: return
    val spoken = summary.spoken()
    val state = summary.unfinished?.let { stateOf(it, isAlone = summary.others == 0) }
    SummaryButton(
        text = summary.text(),
        rest = if (summary.others > 0) SPACE + summary.othersText() else null,
        onClick = { onOpen(firstPage(variables, section, isReadOnly)) },
        modifier =
            modifier.semantics {
                contentDescription = spoken
                state?.let { stateDescription = it }
            },
    ) { size -> StartMark(summary.unfinished, size) }
}

@Composable
private fun StartMark(
    unfinished: ResolvedVariable?,
    size: Dp,
) {
    when {
        unfinished == null -> {
            Icon(painterResource(R.drawable.variableview_variables), contentDescription = null, Modifier.size(size))
        }

        unfinished.problem != null -> {
            StatusMark(Severity.WARNING, contentDescription = null, size = size)
        }

        else -> {
            LoadingIndicator(Modifier.size(size))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun stateOf(
    variable: ResolvedVariable,
    isAlone: Boolean,
): String {
    val state =
        stringResource(
            if (variable.problem != null) R.string.variableview_values_missing else Icons.string.ui_loading,
        )
    return if (isAlone) state else stringResource(Icons.string.ui_name_and_value, variable.variable.title, state)
}

@PreviewLightDark
@Composable
private fun VariableButtonPreview() {
    val note = Variable.Textbox(name = "host", label = "Host", isHidden = false, saved = null)
    val variable = ResolvedVariable(note, emptyList(), VariableValue.All)
    DragonEyeTheme(isMotionRemoved = false) {
        VariableButton(StableList(listOf(variable, variable)), onOpen = {})
    }
}
