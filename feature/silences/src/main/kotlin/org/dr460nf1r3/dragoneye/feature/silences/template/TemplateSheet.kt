package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.label.toPillText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.Duration
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val DETAIL_LINES = 2

/** Asks how a new silence starts. */
@Composable
internal fun TemplateSheet(
    state: TemplateListState,
    actions: TemplateListActions,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose -> TemplateChoices(state, actions, onClose) }
}

@Composable
internal fun TemplateChoices(
    state: TemplateListState,
    actions: TemplateListActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var deleted by rememberSaveable { mutableStateOf<String?>(null) }
    ChoicePage(title = stringResource(R.string.silences_new), onClose = onClose, modifier = modifier) {
        state.error?.let { error ->
            ErrorCard(
                error = error,
                onRetry = null,
                onSignIn = actions.onSignIn,
                title = stringResource(R.string.silences_template_not_deleted),
            )
        }
        if (state.templates.isNotEmpty()) {
            Templates(
                state = state,
                actions = actions,
                onDelete = { deleted = it.name },
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        MainButton(
            text = stringResource(R.string.silences_empty),
            onClick = { actions.onCreate(null) },
            icon = Icons.drawable.ui_add,
        )
    }
    state.templates.find { it.name == deleted }?.let { template ->
        DeletionDialog(
            title = stringResource(R.string.silences_template_delete_question),
            text = stringResource(R.string.silences_template_delete_hint, template.name),
            onDelete = {
                deleted = null
                actions.onDelete(template)
            },
            onDismiss = { deleted = null },
        )
    }
}

@Composable
private fun Templates(
    state: TemplateListState,
    actions: TemplateListActions,
    onDelete: (SilenceTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.headingGap), modifier = modifier) {
        SectionHeading(stringResource(R.string.silences_templates))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            itemsIndexed(state.templates, key = { _, template -> template.name }) { index, template ->
                TemplateRow(
                    template = template,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = state.templates.size),
                    onOpen = { actions.onCreate(template) },
                    onEdit = { actions.onEdit(template) },
                    onDelete = { onDelete(template) },
                    modifier = Modifier.itemMotion(this),
                )
            }
        }
    }
}

@Composable
private fun TemplateRow(
    template: SilenceTemplate,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries =
        listOf(
            Menu.Entry(stringResource(R.string.silences_template_change), onEdit),
            Menu.Entry(stringResource(Icons.string.ui_delete), onDelete),
        )
    ListRow(
        onClick = onOpen,
        shapes = shapes,
        leadingContent = { Icon(painterResource(Icons.drawable.ui_save), contentDescription = null) },
        trailingContent = { OverflowMenu(Menu(entries), Modifier.iconAtEnd()) },
        supportingContent = {
            Text(template.summary(), maxLines = DETAIL_LINES, overflow = TextOverflow.Ellipsis)
        },
        modifier = modifier,
    ) { Text(template.name) }
}

@Composable
@ReadOnlyComposable
private fun SilenceTemplate.summary(): String {
    val duration = timeText().duration(Duration.ofMinutes(minutes.toLong()), isShort = false)
    val labels = matchers.joinToString { matcher -> matcher.toPillText().run { name + value } }
    return stringResource(R.string.silences_template_summary, duration, labels)
}
