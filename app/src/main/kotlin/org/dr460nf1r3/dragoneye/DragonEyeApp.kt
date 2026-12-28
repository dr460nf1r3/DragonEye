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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.device.unlock.PromptedUnlock
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.link.LinkViewModel
import org.dr460nf1r3.dragoneye.lock.AppLockGate
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.lock.UnlockPromptHost
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.Browser
import org.dr460nf1r3.dragoneye.shell.DataLeftNotice
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel

@Composable
internal fun DragonEyeApp(
    isMotionRemoved: Boolean,
    login: LoginViewModel,
    appLock: AppLockViewModel,
    links: LinkViewModel,
    shell: ShellViewModel,
    unlock: PromptedUnlock,
    modifier: Modifier = Modifier,
) {
    val state by shell.state.collectAsStateWithLifecycle()
    val userChanges by shell.userChanges.collectAsStateWithLifecycle()
    val isDataLeft by shell.dataLeft.collectAsStateWithLifecycle()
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
                    userChanges = userChanges,
                    links = links.screens,
                ) { screens ->
                    AppLockGate(state = lock, onUnlock = appLock::unlock) {
                        UnlockPromptHost(unlock)
                        DataLeftNotice(isLeft = isDataLeft, screens = screens)
                    }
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
