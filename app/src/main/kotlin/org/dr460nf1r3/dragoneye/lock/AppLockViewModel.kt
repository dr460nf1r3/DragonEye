package org.dr460nf1r3.dragoneye.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.backup.StartRepair
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import javax.inject.Inject

/**
 * Locks the app at its start and each time it leaves the screen. The lock is only in memory, so it is closed again when
 * Android ends the app.
 */
@HiltViewModel
class AppLockViewModel
    @Inject
    constructor(
        settings: AppLockSettings,
        repair: StartRepair,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(LockState.UNKNOWN)

        val state: StateFlow<LockState> = mutableState.asStateFlow()

        /**
         * Null until the setting is loaded. A restore that did not end can still have the lock of the backup, which
         * must not open the app.
         */
        val enabled: StateFlow<Boolean?> =
            settings.enabled
                .onStart { repair.await() }
                .onEach(::follow)
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        fun unlock() {
            mutableState.value = LockState.OPEN
        }

        fun lock() {
            if (enabled.value == true) mutableState.value = LockState.LOCKED
        }

        // A user who turns the lock on is in the app already, so it closes only when they leave.
        private fun follow(isEnabled: Boolean) {
            when {
                !isEnabled -> mutableState.value = LockState.OPEN
                state.value == LockState.UNKNOWN -> mutableState.value = LockState.LOCKED
            }
        }
    }
