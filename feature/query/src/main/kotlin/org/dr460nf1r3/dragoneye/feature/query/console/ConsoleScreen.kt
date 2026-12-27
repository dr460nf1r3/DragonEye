package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.SmallTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun ConsoleScreen(
    state: ConsoleState,
    text: TextFieldState,
    zone: ZoneId,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val snackbars = remember { SnackbarHostState() }
    KeptMessage((state as? ConsoleState.Open)?.notice, snackbars, actions.onForgetNotice)
    Scaffold(
        topBar = {
            SmallTopBar(
                onBack = actions.onBack,
                actions = { BarActions(state, actions) },
                title = { Text(stringResource(R.string.console_title)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        modifier = modifier.imePadding(),
    ) { insets ->
        val inset = Modifier.padding(insets)
        when (state) {
            ConsoleState.Loading -> {
                LoadingState(inset)
            }

            ConsoleState.NoProfile -> {
                NoProfile(actions.links.common.onOpenSettings, inset)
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
}

@Composable
private fun RowScope.BarActions(
    state: ConsoleState,
    actions: ConsoleActions,
) {
    val links = actions.links
    if (state is ConsoleState.Open) {
        SaveButton(state, actions.onSave)
        BarButton(icon = Icons.drawable.ui_history, description = R.string.console_open_log, onClick = links.onOpenLog)
    }
    OverflowMenu(
        Menu(
            listOf(
                Menu.Entry(stringResource(R.string.targets_title), links.onOpenTargets),
                Menu.Entry(stringResource(R.string.rules_title), links.onOpenRules),
                Menu.Entry(stringResource(R.string.console_stack_health), links.common.onOpenStackHealth),
                Menu.Entry(stringResource(R.string.console_settings), links.common.onOpenSettings),
            ),
        ),
    )
}

@Composable
private fun SaveButton(
    state: ConsoleState.Open,
    onSave: (name: String) -> Unit,
) {
    var isNaming by rememberSaveable { mutableStateOf(false) }
    BarButton(
        icon = R.drawable.console_save,
        description = R.string.console_save,
        onClick = { isNaming = true },
        isEnabled = state.query.expression.isNotBlank(),
    )
    if (isNaming) {
        SaveDialog(
            isKnown = { it in state.savedNames },
            onSave = { name ->
                isNaming = false
                onSave(name)
            },
            onDismiss = { isNaming = false },
        )
    }
}

@Composable
private fun BarButton(
    icon: Int,
    description: Int,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = isEnabled) {
        Icon(painterResource(icon), stringResource(description))
    }
}

@Composable
private fun NoProfile(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.query_no_profile),
        explanation = stringResource(R.string.console_no_profile_hint),
        modifier = modifier,
    ) {
        Button(onOpenSettings) { Text(stringResource(R.string.console_open_settings)) }
    }
}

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
