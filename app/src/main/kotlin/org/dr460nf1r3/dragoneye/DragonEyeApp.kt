package org.dr460nf1r3.dragoneye

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.alertEntries
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.dashboardEntries
import org.dr460nf1r3.dragoneye.feature.history.navigation.historyEntries
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.settingsEntries
import org.dr460nf1r3.dragoneye.feature.silences.navigation.silenceEntries
import org.dr460nf1r3.dragoneye.lock.AppLockGate
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.navigation.alertLinks
import org.dr460nf1r3.dragoneye.navigation.openAlert
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.Browser
import org.dr460nf1r3.dragoneye.shell.Screens
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel

@Composable
internal fun DragonEyeApp(
    isMotionRemoved: Boolean,
    login: LoginViewModel,
    appLock: AppLockViewModel,
    modifier: Modifier = Modifier,
    shell: ShellViewModel = hiltViewModel(),
) {
    val state by shell.state.collectAsStateWithLifecycle()
    val lock by appLock.state.collectAsStateWithLifecycle()
    when (val current = state) {
        ShellState.Loading -> {
            Surface(modifier.fillMaxSize()) {}
        }

        is ShellState.Ready -> {
            CompositionLocalProvider(LocalUriHandler provides rememberBrowser()) {
                AppShell(
                    state = current,
                    isMotionRemoved = isMotionRemoved,
                    screens = screensOf(login, shell),
                    modifier = modifier,
                ) { screens ->
                    AppLockGate(state = lock, onUnlock = appLock::unlock, content = screens)
                }
            }
        }
    }
}

@Composable
private fun rememberBrowser(): Browser {
    val context = LocalContext.current
    val platform = LocalUriHandler.current
    return remember(context, platform) { Browser(context, platform) }
}

/** The screens of all features. The login of an expired session is on the screen of the profile. */
internal fun screensOf(
    login: LoginViewModel,
    shell: ShellViewModel,
): Screens =
    { navigator, transition ->
        val signIn = { navigator.open(shell.loginScreen) }
        dashboardEntries(
            navigator = navigator,
            transition = transition,
            onOpenSettings = { navigator.open(SettingsKey) },
            onSignIn = signIn,
        )
        alertEntries(navigator, navigator.alertLinks(login = shell::loginScreen))
        silenceEntries(navigator, onSignIn = signIn, onOpenAlert = navigator::openAlert)
        historyEntries(navigator, onSignIn = signIn, onOpenAlert = navigator::openAlert)
        settingsEntries(navigator, login)
    }
