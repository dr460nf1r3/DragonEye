package org.dr460nf1r3.dragoneye

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.device.unlock.PromptedUnlock
import org.dr460nf1r3.dragoneye.core.ui.address.AddressHost
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.link.LinkViewModel
import org.dr460nf1r3.dragoneye.lock.AppLockGate
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.lock.UnlockPromptHost
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.DataLeftNotice
import org.dr460nf1r3.dragoneye.shell.LateSilenceNotice
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel

/**
 * The [onOpenAssistant] opens the chat. While it is null, no screen has the icon of the assistant, because it
 * would open nothing.
 */
@Composable
internal fun DragonEyeApp(
    isMotionRemoved: Boolean,
    login: LoginViewModel,
    appLock: AppLockViewModel,
    links: LinkViewModel,
    shell: ShellViewModel,
    unlock: PromptedUnlock,
    modifier: Modifier = Modifier,
    onOpenAssistant: ((BackStackNavigator) -> Unit)? = null,
) {
    val state by shell.state.collectAsStateWithLifecycle()
    val owner by shell.owner.collectAsStateWithLifecycle()
    val isDataLeft by shell.dataLeft.collectAsStateWithLifecycle()
    val silenceProblem by shell.silenceProblem.collectAsStateWithLifecycle()
    val isAssistantOn by shell.assistantOn.collectAsStateWithLifecycle()
    val lock by appLock.state.collectAsStateWithLifecycle()
    when (val current = state) {
        ShellState.Loading -> {
            Surface(modifier.fillMaxSize()) {}
        }

        is ShellState.Ready -> {
            AppShell(
                state = current,
                isMotionRemoved = isMotionRemoved,
                screens = screensOf(login, shell),
                modifier = modifier,
                links = links.screens,
                owner = owner,
                onOpenAssistant = onOpenAssistant.takeIf { isAssistantOn },
            ) { screens ->
                AppLockGate(state = lock, onUnlock = appLock::unlock) {
                    UnlockPromptHost(unlock)
                    AddressHost(links::openDashboard) {
                        DataLeftNotice(isDataLeft) {
                            LateSilenceNotice(
                                problem = silenceProblem,
                                active = owner?.profile,
                                onClose = shell::close,
                                content = screens,
                            )
                        }
                    }
                }
            }
        }
    }
}
