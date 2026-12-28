package org.dr460nf1r3.dragoneye.surface.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenList
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.variableview.ResetButton
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableSheet
import org.dr460nf1r3.dragoneye.core.variableview.rememberVariablePages
import org.dr460nf1r3.dragoneye.core.variableview.variableRows
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The last step for a panel with variables. The [content] comes above the ones of this step. */
@Composable
internal fun VariableSetup(
    values: Content.Variables,
    lookup: VariableLookup,
    actions: WidgetSetupActions,
    insets: PaddingValues,
    content: @Composable () -> Unit,
) {
    val pages = rememberVariablePages()
    val gap = MaterialTheme.spacing.partGap
    ScreenList(insets) {
        item(key = "notices") { Notices(values, content) }
        variableRows(variables = values.source.dashboard, onOpen = pages::open, onEvent = actions.onVariable)
        values.source.sections.forEach { (section, variables) ->
            if (variables.isNotEmpty()) item { Spacer(Modifier.height(gap)) }
            variableRows(
                variables = variables,
                onOpen = pages::open,
                onEvent = actions.onVariable,
                section = section,
            )
        }
        item(key = "buttons") { Buttons(values, actions) }
    }
    VariableSheet(
        pages = pages,
        source = values.source,
        lookup = lookup,
        onEvent = actions.onVariable,
        onSignIn = actions.onOpenApp,
    )
}

@Composable
private fun Notices(
    values: Content.Variables,
    content: @Composable () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.partGap),
        modifier = Modifier.padding(bottom = spacing.sectionGap),
    ) {
        content()
        if (values.isPanelMissing) {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.surface_panel_missing, values.panel),
                explanation = stringResource(R.string.surface_panel_missing_hint),
            )
        } else {
            NoticeCard(
                severity = Severity.INFO,
                title = stringResource(R.string.surface_not_encrypted),
                explanation = stringResource(R.string.surface_not_encrypted_hint),
            )
        }
    }
}

@Composable
private fun Buttons(
    values: Content.Variables,
    actions: WidgetSetupActions,
) {
    val spacing = MaterialTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.partGap),
        modifier = Modifier.padding(top = spacing.sectionGap),
    ) {
        Button(
            onClick = actions.onSave,
            enabled = !values.isBusy && !values.isPanelMissing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (values.isBusy) Icons.string.ui_loading else R.string.surface_save))
        }
        if (values.source.isChanged) ResetButton(onClick = { actions.onVariable(VariableEvent.Reset) })
    }
}
