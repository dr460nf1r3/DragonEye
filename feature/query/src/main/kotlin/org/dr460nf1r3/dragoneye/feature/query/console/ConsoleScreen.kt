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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun ConsoleScreen(
    state: ConsoleState,
    text: TextFieldState,
    zone: ZoneId,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val snackbars = remember { SnackbarHostState() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.console_title)) },
                navigationIcon = { actions.onBack?.let { BackButton(it) } },
                actions = { BarActions(state, snackbars, actions) },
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
                NoProfile(actions.onOpenSettings, inset)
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
    snackbars: SnackbarHostState,
    actions: ConsoleActions,
) {
    if (state is ConsoleState.Open) {
        SaveButton(state, snackbars, actions.onSave)
        BarButton(icon = R.drawable.console_log, description = R.string.console_open_log, onClick = actions.onOpenLog)
    }
    BarButton(
        icon = R.drawable.console_settings,
        description = R.string.console_settings,
        onClick = actions.onOpenSettings,
    )
}

@Composable
private fun SaveButton(
    state: ConsoleState.Open,
    snackbars: SnackbarHostState,
    onSave: (name: String) -> Unit,
) {
    var isNaming by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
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
                scope.launch { snackbars.showSnackbar(resources.getString(R.string.console_saved, name)) }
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
        title = stringResource(R.string.console_no_profile),
        explanation = stringResource(R.string.console_no_profile_hint),
        modifier = modifier,
    ) {
        Button(onOpenSettings) { Text(stringResource(R.string.console_open_settings)) }
    }
}

@PreviewLightDark
@Composable
private fun ConsoleScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ConsoleScreen(
            state = ConsoleState.Open(ConsoleQuery("up")),
            text = rememberTextFieldState("up"),
            zone = ZoneOffset.UTC,
            actions = ConsoleActions(),
        )
    }
}
