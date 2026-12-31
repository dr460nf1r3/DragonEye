package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberHidingBarScroll
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.isStale
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.ChangeHaptic
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionFeedback
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertNotice
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import java.time.Instant
import java.time.ZoneId

@Composable
internal fun AlertDetailRoute(
    fingerprint: String,
    onBack: () -> Unit,
    links: AlertLinks,
    modifier: Modifier = Modifier,
    viewModel: AlertDetailViewModel =
        hiltViewModel<AlertDetailViewModel, AlertDetailViewModel.Factory> { it.create(fingerprint) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    val running by viewModel.actions.collectAsStateWithLifecycle()
    AlertDetailScreen(
        state = state,
        running = running,
        onBack = onBack,
        links = links,
        onRefresh = viewModel::refresh,
        onEvent = viewModel::handle,
        modifier = modifier,
    )
}

@Composable
internal fun AlertDetailScreen(
    state: AlertDetailState,
    running: ActionState,
    onBack: () -> Unit,
    links: AlertLinks,
    onRefresh: () -> Unit,
    onEvent: (ActionEvent) -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = deviceZone(),
) {
    val scroll = rememberHidingBarScroll()
    val snackbars = remember { SnackbarHostState() }
    val opener = addressOpener()
    val content = state as? AlertDetailState.Content
    val time = ShownTime(now = content?.run { loaded.now } ?: Instant.EPOCH, zone = zone)
    val isNextToList = LocalListDetailSceneScope.current != null
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = content?.alert?.name ?: stringResource(R.string.alerts_detail),
                scroll = scroll,
                time = content?.run { loaded.time },
                onBack = onBack.takeUnless { isNextToList },
                actions = BarActions(entries = content?.alert?.let { shareEntries(it, content, zone) }.orEmpty()),
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        modifier = modifier.barScroll(scroll),
    ) { insets ->
        when (state) {
            AlertDetailState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is AlertDetailState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = onRefresh,
                    onSignIn = links.common.onSignIn,
                    modifier = Modifier.padding(insets),
                )
            }

            is AlertDetailState.Content -> {
                Detail(
                    state = state,
                    running = running,
                    time = time,
                    links = links,
                    onRefresh = onRefresh,
                    onEvent = onEvent,
                    onOpenLink = { opener.open(ServerAddress(it)) },
                    insets = insets,
                )
            }
        }
    }
    ActionFeedback(
        state = running,
        snackbars = snackbars,
        time = time,
        onEvent = onEvent,
        onSignIn = links.onOpenProfile,
        onEditNewSilence = links.onEditNewSilence,
    )
}

@Composable
private fun Detail(
    state: AlertDetailState.Content,
    running: ActionState,
    time: ShownTime,
    links: AlertLinks,
    onRefresh: () -> Unit,
    onEvent: (ActionEvent) -> Unit,
    onOpenLink: (String) -> Unit,
    insets: PaddingValues,
) {
    ChangeHaptic(state.alert, state.loaded)
    val spacing = MaterialTheme.spacing
    val section = Modifier.padding(top = spacing.sectionGap)
    val isStale = state.loaded.time.isStale
    val list = rememberLazyListState()
    StayAtTop(list, state.loaded.problem != null)
    RefreshList(
        isRefreshing = state.loaded.isRefreshing,
        onRefresh = onRefresh,
        insets = insets,
        state = list,
    ) {
        problem(state.loaded, onRefresh = onRefresh, onSignIn = links.common.onSignIn)
        if (state.alert == null) {
            item(key = "gone") {
                Gone(notFiringSince = time.moment(state.loaded.time.readAt).takeIf { isStale })
            }
        } else {
            item(key = "hero") {
                AlertHero(
                    profile = state.loaded.profile.id,
                    alert = state.alert,
                    silence = state.silences.longest(),
                    isRunning = running.isRunning(state.loaded.profile.id, state.alert),
                    time = time,
                    isStale = isStale,
                    onEvent = onEvent,
                )
            }
            silences(
                state = state,
                running = running,
                time = time,
                links = links,
                onEvent = onEvent,
                modifier = section,
            )
            facts(
                alert = state.alert,
                onOpenLink = onOpenLink,
                onOpenRule = { links.onOpenRule(state.alert) },
                onShowLogs = { links.onShowLogs(state.alert) },
                modifier = section,
            )
        }
        item(key = "earlier") {
            EarlierSection(
                occurrences = state.occurrences,
                time = time,
                onOpenHistory = { links.onOpenHistory(state.fingerprint) },
                modifier = section,
            )
        }
    }
}

private fun LazyListScope.problem(
    loaded: AlertFeed.State.Loaded,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
) {
    if (loaded.problem != null) {
        item(key = "problem") {
            AlertNotice(
                loaded = loaded,
                onRefresh = onRefresh,
                onSignIn = onSignIn,
                modifier = Modifier.padding(bottom = MaterialTheme.spacing.cardGap),
            )
        }
    }
}

@Composable
private fun Gone(notFiringSince: String?) {
    NoticeCard(
        severity = if (notFiringSince == null) Severity.OK else Severity.NEUTRAL,
        title =
            notFiringSince?.let { stringResource(R.string.alerts_gone_at, it) }
                ?: stringResource(R.string.alerts_gone),
        explanation = stringResource(R.string.alerts_gone_hint),
    )
}

private fun LazyListScope.silences(
    state: AlertDetailState.Content,
    running: ActionState,
    time: ShownTime,
    links: AlertLinks,
    onEvent: (ActionEvent) -> Unit,
    modifier: Modifier,
) {
    if (state.silences.isNotEmpty()) {
        item(key = "silences") {
            Section(stringResource(R.string.alerts_silences), modifier) {
                state.silences.forEach { silence ->
                    SilenceCard(
                        profile = state.loaded.profile.id,
                        silence = silence,
                        isRunning = running.isRunning(silence.id),
                        time = time,
                        onEvent = onEvent,
                        onOpen = { links.onOpenSilence(silence.id) },
                    )
                }
            }
        }
    }
}

private fun LazyListScope.facts(
    alert: Alert,
    onOpenLink: (String) -> Unit,
    onOpenRule: () -> Unit,
    onShowLogs: () -> Unit,
    modifier: Modifier,
) {
    item(key = "annotations") {
        Annotations(
            alert = alert,
            onOpenLink = onOpenLink,
            onOpenRule = onOpenRule,
            onShowLogs = onShowLogs,
            modifier = modifier,
        )
    }
    item(key = "labels") {
        Section(stringResource(R.string.alerts_labels), modifier) { LabelChips(Labels(alert.labels)) }
    }
    item(key = "receivers") {
        Section(stringResource(R.string.alerts_receiver), modifier) { Text(alert.receivers.joinToString()) }
    }
}

@PreviewLightDark
@Composable
private fun AlertDetailScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        AlertDetailScreen(
            state = AlertDetailState.Loading,
            running = ActionState(),
            onBack = {},
            links = AlertLinks(),
            onRefresh = {},
            onEvent = {},
        )
    }
}
