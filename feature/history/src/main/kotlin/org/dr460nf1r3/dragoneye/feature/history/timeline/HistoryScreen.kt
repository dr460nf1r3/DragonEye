package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.history.R
import org.dr460nf1r3.dragoneye.feature.history.detail.EntryDetail
import java.time.ZoneId
import java.time.ZoneOffset

private val TWO_PANES = 840.dp

/** With [isOneAlert] the screen has the history of a single alert, so it needs no label filter. */
@Composable
internal fun HistoryScreen(
    state: HistoryState,
    zone: ZoneId,
    isOneAlert: Boolean,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val alertName = if (isOneAlert) state.alertName else null
    Scaffold(
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                subtitle = alertName?.let { name -> { Text(name) } },
                navigationIcon = { BackButton(actions.onBack) },
                scrollBehavior = scroll,
            )
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            HistoryState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            HistoryState.NoProfile -> {
                EmptyState(
                    title = stringResource(R.string.history_no_profile),
                    explanation = stringResource(R.string.history_no_profile_hint),
                    modifier = Modifier.padding(insets),
                )
            }

            HistoryState.NoRelay -> {
                EmptyState(
                    title = stringResource(R.string.history_no_relay),
                    explanation = stringResource(R.string.history_no_relay_hint),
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
    get() = entries.firstOrNull()?.run { occurrence.alertName }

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
    val detail: @Composable () -> Unit = {
        val content = state.timeline as? Timeline.Content
        if (entry != null && content != null) {
            EntryDetail(
                entry = entry,
                text = entryText(zone, content.loadedAt),
                isOneAlert = isOneAlert,
                actions = actions.closing(close),
            )
        }
    }
    BoxWithConstraints(
        Modifier
            .padding(top = insets.calculateTopPadding())
            .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal)),
    ) {
        val isWide = maxWidth >= TWO_PANES
        Row {
            HistoryList(
                state = state,
                zone = zone,
                selection = Selection(chosen, isOneAlert, onSelect = { chosen = it }),
                actions = actions,
                insets = insets,
                modifier = Modifier.weight(1f),
            )
            if (isWide && state.entries.isNotEmpty()) {
                DetailPane(isEmpty = entry == null, bottom = insets.calculateBottomPadding(), content = detail)
            }
        }
        if (!isWide && entry != null) {
            ModalBottomSheet(onDismissRequest = close) { detail() }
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
