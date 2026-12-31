package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.QueryScaffold
import org.dr460nf1r3.dragoneye.core.queryview.SaveQuestion
import org.dr460nf1r3.dragoneye.core.queryview.keptActions
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.navigation.menuEntries
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun ConsoleScreen(
    state: ConsoleState,
    text: TextFieldState,
    zone: ZoneId,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
    firstName: String? = null,
) {
    var isNaming by rememberSaveable { mutableStateOf(firstName != null) }
    QueryScaffold(
        title = stringResource(R.string.console_title),
        onBack = actions.onBack,
        actions = barActions(state, actions.links, onSave = { isNaming = true }),
        notice = (state as? ConsoleState.Open)?.run { kept.notice },
        onForgetNotice = actions.onForgetNotice,
        modifier = modifier,
    ) { insets ->
        val inset = Modifier.padding(insets)
        when (state) {
            ConsoleState.Loading -> {
                LoadingState(inset)
            }

            ConsoleState.NoProfile -> {
                MissingSetup(
                    title = R.string.query_no_profile,
                    explanation = R.string.console_no_profile_hint,
                    onOpenSettings = actions.links.common.onOpenSettings,
                    modifier = inset,
                )
            }

            is ConsoleState.Open -> {
                ConsolePanes(
                    state = state,
                    text = text,
                    zone = zone,
                    actions = actions,
                    modifier = inset,
                )
            }
        }
    }
    if (isNaming && state is ConsoleState.Open) {
        SaveQuestion(
            kept = state.kept,
            onSave = actions.onSave,
            onClose = { isNaming = false },
            firstName = firstName.orEmpty(),
        )
    }
}

@Composable
@ReadOnlyComposable
private fun barActions(
    state: ConsoleState,
    links: ConsoleLinks,
    onSave: () -> Unit,
): BarActions =
    BarActions(
        icons =
            if (state is ConsoleState.Open) {
                keptActions(canSave = state.query.expression.isNotBlank(), onSave = onSave, onOpenLog = links.onOpenLog)
            } else {
                emptyList()
            },
        entries =
            listOf(
                Menu.Entry(
                    label = stringResource(R.string.targets_title),
                    onClick = links.onOpenTargets,
                    icon = R.drawable.query_targets,
                ),
                Menu.Entry(
                    label = stringResource(R.string.rules_title),
                    onClick = links.onOpenRules,
                    icon = R.drawable.query_rules,
                ),
            ),
        common = links.common.menuEntries(),
    )

@PreviewLightDark
@Composable
private fun ConsoleScreenPreview() {
    val period = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(3600))
    DragonEyeTheme(isMotionRemoved = false) {
        ConsoleScreen(
            state = ConsoleState.Open(ConsoleQuery("up"), period),
            text = rememberTextFieldState("up"),
            zone = ZoneOffset.UTC,
            actions = ConsoleActions(),
        )
    }
}
