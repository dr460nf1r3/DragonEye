package org.dr460nf1r3.dragoneye.link

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.dr460nf1r3.dragoneye.backup.StartRepair
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.lock.AppLockGate
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.surface.setup.SetupGate
import javax.inject.Inject

/** The setup of a widget opens without the main activity, so it has a lock of its own. */
@Stable
internal class AppSetupGate
    @Inject
    constructor(
        private val settings: AppLockSettings,
        private val repair: StartRepair,
    ) : SetupGate {
        @Composable
        override fun Guard(content: @Composable () -> Unit) {
            val activity = LocalActivity.current
            val lock = viewModel { AppLockViewModel(settings, repair) }
            val state by lock.state.collectAsStateWithLifecycle()
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (activity?.isChangingConfigurations != true) lock.lock()
            }
            AppLockGate(state = state, onUnlock = lock::unlock, content = content)
        }
    }
