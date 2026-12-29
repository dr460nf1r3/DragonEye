package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/**
 * Shows the last one of the open [pages], and back leads to the one before it. A choice also goes back, so the user can
 * change several variables of the list.
 */
@Composable
public fun VariableSheet(
    pages: VariablePages,
    source: VariableSource,
    lookup: VariableLookup,
    onEvent: (VariableEvent) -> Unit,
    onSignIn: () -> Unit,
) {
    val shown = StableList(pages.stack.takeWhile(source::has))
    if (shown.isEmpty()) return
    val goBack = { pages.stack = shown.dropLast(1) }
    ChoiceSheet(onDismiss = { pages.stack = emptyList() }) { onClose ->
        PageStack(shown, goBack) { page ->
            Page(
                page = page,
                source = source,
                lookup = lookup,
                onOpen = { pages.stack = shown + it },
                onSignIn = onSignIn,
                onClose = onClose,
                onEvent = { event ->
                    onEvent(event)
                    val isDone = event is VariableEvent.Choose && page !is VariablePage.Overview
                    if (isDone || event == VariableEvent.Reset) goBack()
                },
            )
        }
    }
}

@Composable
private fun Page(
    page: VariablePage,
    source: VariableSource,
    lookup: VariableLookup,
    onOpen: (VariablePage) -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onEvent: (VariableEvent) -> Unit,
) {
    val variables = source.variablesIn(page.section)
    when (page) {
        is VariablePage.Overview -> {
            OverviewPage(
                page = page,
                variables = StableList(variables),
                isChanged = source.isChanged,
                onOpen = onOpen,
                onClose = onClose,
                onEvent = onEvent,
            )
        }

        is VariablePage.OfVariable -> {
            variables.find { it.variable.name == page.name }?.let { variable ->
                EditPage(
                    page = page,
                    variable = variable,
                    lookup = lookup,
                    onSignIn = onSignIn,
                    onClose = onClose,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun OverviewPage(
    page: VariablePage.Overview,
    variables: StableList<ResolvedVariable>,
    isChanged: Boolean,
    onOpen: (VariablePage) -> Unit,
    onClose: () -> Unit,
    onEvent: (VariableEvent) -> Unit,
) {
    val title = if (page.isMenu) R.string.variableview_more_variables else R.string.variableview_all_variables
    VariableOverview(
        title = stringResource(title),
        variables = StableList(variables.filter { !page.isMenu || it.variable.traits.place == Place.MENU }),
        section = page.section,
        isResettable = isChanged && page.section == null && !page.isMenu,
        onOpen = onOpen,
        onClose = onClose,
        onEvent = onEvent,
    )
}

@Composable
private fun EditPage(
    page: VariablePage.OfVariable,
    variable: ResolvedVariable,
    lookup: VariableLookup,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onEvent: (VariableEvent) -> Unit,
) {
    val key = page.key
    val choose = { value: VariableValue -> onEvent(VariableEvent.Choose(key, value)) }
    when (page) {
        is VariablePage.Value -> {
            ValueChoice(
                variable = variable,
                onChoose = choose,
                onRetry = { onEvent(VariableEvent.Retry) },
                onSignIn = onSignIn,
                onClose = onClose,
                onSearch = { lookup.search(key, it) },
            )
        }

        is VariablePage.Filter -> {
            FilterChoice(
                variable = variable,
                key = key,
                filter = page.index?.let(variable.filtered.filters::getOrNull),
                lookup = lookup,
                onDone = { choose(variable.filtered.with(page.index, it)) },
                onSignIn = onSignIn,
                onClose = onClose,
            )
        }

        is VariablePage.Groups -> {
            GroupChoice(
                variable = variable,
                key = key,
                lookup = lookup,
                onChoose = { choose(variable.filtered.copy(groups = it)) },
                onSignIn = onSignIn,
                onClose = onClose,
            )
        }
    }
}
