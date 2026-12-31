package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.toTemplate
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeEffect
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.template.NewSilenceButton
import org.dr460nf1r3.dragoneye.feature.silences.template.TemplateListActions
import org.dr460nf1r3.dragoneye.feature.silences.template.TemplateListState
import org.dr460nf1r3.dragoneye.feature.silences.template.TemplateListViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun SilenceListRoute(
    onOpen: (SilenceId) -> Unit,
    onCreate: (SilenceTemplate?) -> Unit,
    onSaveTemplate: (SilenceTemplate) -> Unit,
    onEditTemplate: (SilenceTemplate) -> Unit,
    common: CommonLinks,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SilenceListViewModel = hiltViewModel(),
    templateViewModel: TemplateListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by templateViewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    SilenceListScreen(
        state = state,
        templates = templates,
        zone = deviceZone(),
        actions =
            SilenceListActions(
                onBack = onBack,
                common = common,
                templates =
                    TemplateListActions(
                        onCreate = onCreate,
                        onEdit = onEditTemplate,
                        onDelete = templateViewModel::delete,
                        onForgetError = templateViewModel::forgetError,
                        onSignIn = common.onSignIn,
                    ),
                onSaveTemplate = { onSaveTemplate(it.toDraft().toTemplate(now = it.start)) },
                onOpen = { onOpen(it.id) },
                onRefresh = viewModel::refresh,
                onExtend = viewModel::extend,
                onExpire = viewModel::expire,
                onConfirm = viewModel::confirm,
                onCancel = viewModel::cancel,
                onUndo = viewModel::undo,
                onRetry = viewModel::retry,
                onConsumeNotice = viewModel::consumeNotice,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun SilenceListScreen(
    state: SilenceListState,
    zone: ZoneId,
    actions: SilenceListActions,
    modifier: Modifier = Modifier,
    templates: TemplateListState = TemplateListState(),
) {
    val scroll = rememberBarScroll()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? SilenceListState.Content
    NoticeEffect(
        notice = content?.notice,
        text = content?.notice?.text(zone),
        isFailure = content?.notice is SilenceNotice.Failed,
        host = snackbars,
        button = content?.notice?.button(),
        onButton = if (content?.notice is SilenceNotice.Failed) actions.onRetry else actions.onUndo,
        onConsume = actions.onConsumeNotice,
    )
    val question = content?.question?.submission
    if (question != null) {
        ManyAlertsDialog(
            alerts = question.alerts,
            refusal = question.refusal,
            onConfirm = actions.onConfirm,
            onCancel = actions.onCancel,
        )
    }
    Scaffold(
        modifier = modifier.barScroll(scroll),
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.silences_title),
                scroll = scroll,
                onBack = actions.onBack,
                time = content?.time,
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        floatingActionButton = {
            if (content != null) NewSilenceButton(templates, actions.templates)
        },
    ) { insets ->
        SilenceListBody(state = state, zone = zone, actions = actions, insets = insets)
    }
}

@Composable
private fun SilenceListBody(
    state: SilenceListState,
    zone: ZoneId,
    actions: SilenceListActions,
    insets: PaddingValues,
) {
    val inside = Modifier.padding(insets)
    when (state) {
        SilenceListState.Loading -> {
            LoadingState(inside)
        }

        SilenceListState.NoProfile -> {
            MissingSetup(
                title = R.string.silences_no_profile,
                explanation = R.string.silences_no_profile_hint,
                onOpenSettings = actions.common.onOpenSettings,
                modifier = inside,
            )
        }

        SilenceListState.NoAlertmanager -> {
            MissingSetup(
                title = R.string.silences_no_alertmanager,
                explanation = R.string.silences_no_alertmanager_hint,
                onOpenSettings = actions.common.onOpenSettings,
                modifier = inside,
            )
        }

        is SilenceListState.Failed -> {
            ErrorState(
                error = state.error,
                onRetry = actions.onRefresh,
                onSignIn = actions.common.onSignIn,
                modifier = inside,
            )
        }

        is SilenceListState.Content -> {
            SilenceSections(state = state, zone = zone, actions = actions, insets = insets)
        }
    }
}

@PreviewLightDark
@Composable
private fun SilenceListScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        val state = SilenceListState.Content(emptyList(), DataTime(Instant.EPOCH))
        SilenceListScreen(state, ZoneOffset.UTC, SilenceListActions())
    }
}
