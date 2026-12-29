package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage

/** The labels by which the user groups the queries. */
@Composable
internal fun GroupChoice(
    variable: ResolvedVariable,
    key: VariableKey,
    lookup: VariableLookup,
    onChoose: (List<String>) -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoicePage(
        title = stringResource(R.string.variableview_group_by),
        onClose = onClose,
        modifier = modifier,
        explanation = variable.variable.traits.description,
    ) {
        SuggestionAnswer(key, ask = { lookup.labels(key) }, onSignIn = onSignIn) { labels ->
            SeveralOptions(
                options = remember(labels) { labels.toOptions() },
                kind = ListKind(isMulti = true),
                start = SeveralChosen(variable.filtered.groups.toOptions()),
                isEmptyAllowed = true,
                onApply = { chosen -> onChoose(chosen.options.map { it.value }) },
            )
        }
    }
}
