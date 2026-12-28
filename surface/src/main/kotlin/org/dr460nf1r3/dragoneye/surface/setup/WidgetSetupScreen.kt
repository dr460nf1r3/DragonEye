package org.dr460nf1r3.dragoneye.surface.setup

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenList
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step

@Composable
internal fun WidgetSetupRoute(
    viewModel: WidgetSetupViewModel,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    SideEffect(state.content) { if (state.content == Content.Done) currentOnDone() }
    BackHandler(enabled = state.isBackPossible, onBack = viewModel::goBack)
    WidgetSetupScreen(
        state = state,
        lookup = viewModel.lookup,
        actions =
            WidgetSetupActions(
                onChoose = viewModel::choose,
                onBack = if (state.isBackPossible) viewModel::goBack else onCancel,
                onRetry = viewModel::retry,
                onVariable = viewModel::change,
                onSave = viewModel::save,
                onOpenApp = onOpenApp,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun WidgetSetupScreen(
    state: SetupState,
    lookup: VariableLookup,
    actions: WidgetSetupActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val words = state.step.words
    Scaffold(
        topBar = {
            ScreenTopBar(title = stringResource(words.title), scrollBehavior = scroll, onBack = actions.onBack)
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        val content = state.content
        if (content is Content.Failed) {
            ErrorState(
                error = content.error,
                onRetry = actions.onRetry,
                onSignIn = actions.onOpenApp,
                modifier = Modifier.padding(insets),
            )
        } else if (content is Content.Variables) {
            VariableSetup(values = content, lookup = lookup, actions = actions, insets = insets) {
                if (state.isValueHidden) LockNotice()
            }
        } else if (content !is Content.Choices) {
            LoadingState(Modifier.padding(insets))
        } else if (content.all.isEmpty()) {
            EmptyState(
                title = words.empty?.let { stringResource(it) }.orEmpty(),
                explanation = words.emptyHint?.let { stringResource(it) }.orEmpty(),
                modifier = Modifier.padding(insets),
            )
        } else {
            ChoiceList(
                choices = content,
                isValueHidden = state.isValueHidden,
                onChoose = actions.onChoose,
                insets = insets,
            )
        }
    }
}

@Composable
private fun ChoiceList(
    choices: Content.Choices,
    isValueHidden: Boolean,
    onChoose: (String) -> Unit,
    insets: PaddingValues,
) {
    val spacing = MaterialTheme.spacing
    ScreenList(insets) {
        if (isValueHidden) {
            item(key = "notice") {
                LockNotice(Modifier.padding(bottom = spacing.sectionGap))
            }
        }
        items(count = choices.all.size, key = { "choice-${choices.all[it].id}" }) { index ->
            ChoiceRow(
                choices = choices,
                index = index,
                onChoose = onChoose,
                modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
            )
        }
    }
}

@Composable
private fun LockNotice(modifier: Modifier = Modifier) {
    NoticeCard(
        severity = Severity.INFO,
        title = stringResource(R.string.surface_lock_notice),
        explanation = stringResource(R.string.surface_lock_notice_hint),
        modifier = modifier,
    )
}

@Composable
private fun ChoiceRow(
    choices: Content.Choices,
    index: Int,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val choice = choices.all[index]
    val detail = choice.refusal?.let { stringResource(it.hint) } ?: choice.detail
    SegmentedListItem(
        onClick = { onChoose(choice.id) },
        enabled = choice.refusal == null,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = choices.all.size),
        modifier = modifier,
        colors = choiceColors(),
        overlineContent =
            R.string.surface_starred
                .takeIf { choice.isStarred }
                ?.let { { Text(stringResource(it)) } },
        supportingContent = detail?.let { { Text(it) } },
    ) {
        Text(choice.title.ifEmpty { stringResource(R.string.surface_untitled) })
    }
}

@get:StringRes
private val Refusal.hint: Int
    get() =
        when (this) {
            Refusal.CONFIDENTIAL -> R.string.surface_confidential_hint
            Refusal.TRANSFORMATION -> R.string.surface_transformation_hint
        }

// The reason must be readable although its row is disabled.
@Composable
private fun choiceColors() =
    rowColors().copy(disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant)

@PreviewLightDark
@Composable
private fun WidgetSetupScreenPreview() {
    val nodes = SetupChoice(id = "nodes", title = "Nodes", detail = "Linux", isStarred = true)
    DragonEyeTheme(isMotionRemoved = false) {
        WidgetSetupScreen(
            state = SetupState(step = Step.DASHBOARD, content = Content.Choices(listOf(nodes))),
            lookup = VariableLookup.None,
            actions = WidgetSetupActions(),
        )
    }
}
