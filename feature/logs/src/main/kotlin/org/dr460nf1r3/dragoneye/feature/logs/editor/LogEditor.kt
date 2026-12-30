package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.queryview.PeriodButton
import org.dr460nf1r3.dragoneye.core.queryview.QueryField
import org.dr460nf1r3.dragoneye.core.queryview.RunButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsActions
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsState
import java.time.ZoneId

private const val SAMPLE = """{job="nginx"} |= "error""""

/** The query in one of the two modes, with its period. The [text] is the one of the code mode. */
@Composable
internal fun LogEditor(
    state: LogsState.Open,
    text: TextFieldState,
    zone: ZoneId,
    actions: LogsActions,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        if (draft.mode == LogDraft.Mode.BUILDER) {
            BuilderEditor(
                query = state.builder ?: BuilderQuery(),
                choices = state.choices,
                onAsk = actions.onAskLabels,
                onChange = actions.onBuild,
            )
        } else {
            QueryField(
                text = text,
                description = stringResource(R.string.logs_field),
                sample = SAMPLE,
                onRun = actions.onRun,
            )
        }
        hintFor(draft, state.builder)?.let { hint ->
            Text(
                text = stringResource(hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LogControls(state = state, zone = zone, actions = actions)
    }
}

@Composable
private fun LogControls(
    state: LogsState.Open,
    zone: ZoneId,
    actions: LogsActions,
) {
    val draft = state.draft
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        ChipRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ConnectedChoice(
                options = LogDraft.Mode.entries,
                chosen = draft.mode,
                onChoose = actions.onSwitch,
                isEnabled = { it == LogDraft.Mode.CODE || state.builder != null },
            ) { mode -> stringResource(mode.label) }
            RunButton(
                canRun = draft.isRunnable(),
                isRunning = state.result.isRunning,
                onRun = actions.onRun,
                onStop = actions.onStop,
                isLive = state.live.isOn,
            )
        }
        ChipRow {
            PeriodButton(window = draft.window, period = state.period, zone = zone, onChoose = actions.onShowWindow)
            if (state.live.isOn) {
                LiveStatus(live = state.live, modifier = Modifier.weight(1f))
            } else {
                SecondButton(
                    text = stringResource(R.string.logs_live),
                    onClick = actions.onLive,
                    isEnabled = draft.canBeLive(),
                    icon = R.drawable.logs_live,
                )
            }
        }
    }
}

// Why a button of the editor is off.
@StringRes
private fun hintFor(
    draft: LogDraft,
    builder: BuilderQuery?,
): Int? =
    when {
        builder == null -> R.string.logs_not_in_builder
        draft.mode == LogDraft.Mode.CODE || builder.isRunnable || builder == BuilderQuery() -> null
        builder.matchers.any { !it.matches(emptyMap()) } -> R.string.logs_wrong_regex
        else -> R.string.logs_needs_label
    }

@get:StringRes
private val LogDraft.Mode.label: Int
    get() =
        when (this) {
            LogDraft.Mode.BUILDER -> R.string.logs_builder
            LogDraft.Mode.CODE -> R.string.logs_code
        }
