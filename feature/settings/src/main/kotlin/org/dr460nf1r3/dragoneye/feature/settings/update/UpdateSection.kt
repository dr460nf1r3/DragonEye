package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.feature.settings.R

/** The rows below the heading of the section. */
@Composable
internal fun UpdateSection(
    state: UpdatesState,
    actions: UpdateActions,
    modifier: Modifier = Modifier,
) {
    val count = if (state.isOn) 3 else 2
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), modifier = modifier) {
        state.notice?.let { notice ->
            NewVersion(notice, actions, Modifier.padding(bottom = MaterialTheme.spacing.itemGap))
        }
        SwitchRow(
            name = stringResource(R.string.settings_updates_check),
            hint =
                stringResource(
                    if (state.progress.isSaveFailed) {
                        R.string.settings_updates_not_saved
                    } else {
                        R.string.settings_updates_hint
                    },
                ),
            isOn = state.isOn,
            onChange = actions.onChoose,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = count),
        )
        if (state.isOn) {
            SegmentedListItem(
                onClick = actions.onCheck,
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = count),
                colors = rowColors(),
                enabled = !state.progress.isChecking,
                supportingContent = {
                    Text(state.lastCheck(), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                },
            ) { Text(stringResource(R.string.settings_updates_now)) }
        }
        SegmentedListItem(
            onClick = { actions.onOpenChanges(ShownChanges.INSTALLED) },
            shapes = ListItemDefaults.segmentedShapes(index = count - 1, count = count),
            colors = rowColors(),
            supportingContent = { Text(stringResource(R.string.settings_updates_installed, state.installed)) },
        ) { Text(stringResource(R.string.settings_updates_own)) }
    }
}

@Composable
private fun NewVersion(
    notice: UpdateNotice,
    actions: UpdateActions,
    modifier: Modifier = Modifier,
) {
    NoticeCard(
        severity = Severity.INFO,
        title = stringResource(R.string.settings_updates_available, notice.version),
        explanation = stringResource(R.string.settings_updates_file, notice.file).withWatch(notice.watchFile),
        modifier = modifier,
    ) {
        ChipRow(Modifier.fillMaxWidth()) {
            notice.changes.page?.let { page ->
                Button(onClick = { actions.onOpenPage(page) }) { Text(stringResource(R.string.settings_updates_page)) }
            }
            NoticeButton(
                label = stringResource(R.string.settings_updates_news),
                onClick = { actions.onOpenChanges(ShownChanges.NEWEST) },
            )
        }
    }
}

/** The phone cannot install the watch app, so the user has to know that there is a second file. */
@Composable
@ReadOnlyComposable
internal fun String.withWatch(file: String?): String =
    if (file == null) this else "$this\n\n" + stringResource(R.string.settings_updates_watch, file)

@Composable
@ReadOnlyComposable
private fun UpdatesState.lastCheck(): String {
    val failure = progress.failure
    return when {
        progress.isChecking -> stringResource(R.string.settings_updates_running)
        failure != null -> stringResource(failure.reason)
        checkedAt != null -> stringResource(R.string.settings_updates_last, timeText().moment(checkedAt))
        else -> stringResource(R.string.settings_updates_never)
    }
}

@get:StringRes
private val CheckFailure.reason: Int
    get() =
        when (this) {
            CheckFailure.UNREACHABLE -> R.string.settings_updates_unreachable
            CheckFailure.LIMIT_REACHED -> R.string.settings_updates_limit
            CheckFailure.NO_RELEASE -> R.string.settings_updates_no_release
            CheckFailure.UNREADABLE -> R.string.settings_updates_unreadable
        }
