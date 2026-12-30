package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ListWithDetail
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth
import org.dr460nf1r3.dragoneye.feature.history.R
import org.dr460nf1r3.dragoneye.feature.history.detail.EntryDetail
import java.time.ZoneId
import java.time.ZoneOffset

/** With [isOneAlert] the screen has the history of a single alert, so it needs no label filter. */
@Composable
internal fun HistoryScreen(
    state: HistoryState,
    zone: ZoneId,
    isOneAlert: Boolean,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    val alertName = if (isOneAlert) state.alertName else null
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.history_title),
                scrollBehavior = scroll,
                subtitle = alertName,
                time = state.time,
                onBack = actions.onBack,
            )
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            HistoryState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            HistoryState.NoProfile -> {
                MissingSetup(
                    title = R.string.history_no_profile,
                    explanation = R.string.history_no_profile_hint,
                    onOpenSettings = actions.common.onOpenSettings,
                    modifier = Modifier.padding(insets),
                )
            }

            HistoryState.NoRelay -> {
                MissingSetup(
                    title = R.string.history_no_relay,
                    explanation = R.string.history_no_relay_hint,
                    onOpenSettings = actions.common.onOpenSettings,
                    modifier = Modifier.padding(insets),
                )
            }

            is HistoryState.Open -> {
                HistoryPanes(state = state, zone = zone, isOneAlert = isOneAlert, actions = actions, insets = insets)
            }
        }
    }
}

private val HistoryState.alertName: String?
    get() = entries.firstOrNull()?.run { occurrence.name }

private val HistoryState.time: DataTime?
    get() = ((this as? HistoryState.Open)?.timeline as? Timeline.Content)?.time

private val HistoryState.entries: List<HistoryEntry>
    get() = ((this as? HistoryState.Open)?.timeline as? Timeline.Content)?.entries.orEmpty()

// A wide window shows the chosen entry next to the list, and a phone shows it in a sheet.
@Composable
private fun HistoryPanes(
    state: HistoryState.Open,
    zone: ZoneId,
    isOneAlert: Boolean,
    actions: HistoryActions,
    insets: PaddingValues,
) {
    var chosen by rememberSaveable { mutableStateOf<Long?>(null) }
    val entry = state.entries.find { it.occurrence.id == chosen }
    val close = { chosen = null }
    val detail: @Composable (onClose: (() -> Unit)?) -> Unit = { onClose ->
        val content = state.timeline as? Timeline.Content
        if (entry != null && content != null) {
            EntryDetail(
                entry = entry,
                text = entryText(zone, content.loadedAt),
                isOneAlert = isOneAlert,
                actions = actions.closing(close),
                onClose = onClose,
            )
        } else {
            EmptyState(
                title = stringResource(R.string.history_choose),
                explanation = stringResource(R.string.history_choose_hint),
            )
        }
    }
    BoxWithConstraints {
        val isWide = maxWidth >= WindowWidth.Expanded
        val pane: @Composable () -> Unit = { detail(null) }
        ListWithDetail(insets = insets, detail = pane.takeIf { isWide && state.entries.isNotEmpty() }) { listInsets ->
            HistoryList(
                state = state,
                zone = zone,
                selection = Selection(chosen, isOneAlert, onSelect = { chosen = it }),
                actions = actions,
                insets = listInsets,
            )
        }
        if (!isWide && entry != null) {
            ChoiceSheet(onDismiss = close) { onClose -> detail(onClose) }
        }
    }
}

// An action that leaves the entry or changes the list also closes the sheet.
private fun HistoryActions.closing(close: () -> Unit): HistoryActions =
    copy(
        onAdd = { matcher ->
            close()
            onAdd(matcher)
        },
        onOpenAlert = { fingerprint ->
            close()
            onOpenAlert(fingerprint)
        },
        onOpenHistory = { fingerprint ->
            close()
            onOpenHistory(fingerprint)
        },
    )

@PreviewLightDark
@Composable
private fun HistoryScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        HistoryScreen(
            state = HistoryState.NoRelay,
            zone = ZoneOffset.UTC,
            isOneAlert = false,
            actions = HistoryActions(),
        )
    }
}
