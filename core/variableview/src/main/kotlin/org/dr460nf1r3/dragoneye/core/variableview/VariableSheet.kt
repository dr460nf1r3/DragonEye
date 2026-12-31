package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.PageStack
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/**
 * Shows the last one of the open [pages], and back leads to the one before it. A choice also goes back, so the user can
 * change several variables of the list. With a [readOnlyReason], for example in a snapshot, only the list is open. It
 * shows the reason and the values.
 */
@Composable
public fun VariableSheet(
    pages: VariablePages,
    source: VariableSource,
    lookup: VariableLookup,
    onEvent: (VariableEvent) -> Unit,
    onSignIn: () -> Unit,
    readOnlyReason: String? = null,
) {
    val isOpen = { page: VariablePage -> readOnlyReason == null || page is VariablePage.Overview }
    val shown = StableList(pages.stack.takeWhile { source.has(it) && isOpen(it) })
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
                    if (event != VariableEvent.Retry && page !is VariablePage.Overview) goBack()
                },
                readOnlyReason = readOnlyReason,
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
    readOnlyReason: String?,
) {
    val variables = source.variablesIn(page.section)
    val isResettable = source.isChanged && page.section == null && readOnlyReason == null
    when (page) {
        is VariablePage.Overview -> {
            VariableList(
                variables = StableList(variables),
                section = page.section,
                isResettable = isResettable,
                readOnlyReason = readOnlyReason,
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
                    isResettable = isResettable && variables.size == 1,
                    onSignIn = onSignIn,
                    onClose = onClose,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun VariableList(
    variables: StableList<ResolvedVariable>,
    section: SectionKey?,
    isResettable: Boolean,
    readOnlyReason: String?,
    onOpen: (VariablePage) -> Unit,
    onClose: () -> Unit,
    onEvent: (VariableEvent) -> Unit,
) {
    ChoicePage(
        title = stringResource(R.string.variableview_variables),
        onClose = onClose,
        explanation = readOnlyReason,
        action = { if (isResettable) ResetAction(onClick = { onEvent(VariableEvent.Reset) }) },
    ) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            variableRows(
                variables = variables,
                onOpen = onOpen,
                onEvent = onEvent,
                section = section,
                isReadOnly = readOnlyReason != null,
            )
        }
    }
}

// The list has the reset for all variables. A single variable opens without the list, so its page has it too.
@Composable
private fun EditPage(
    page: VariablePage.OfVariable,
    variable: ResolvedVariable,
    lookup: VariableLookup,
    isResettable: Boolean,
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
                onReset = { onEvent(VariableEvent.Reset) }.takeIf { isResettable },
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
