package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.backup.Backups
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** For the settings and the welcome page. */
@HiltViewModel
class RestoreViewModel
    @Inject
    constructor(
        private val backups: Backups,
        private val files: BackupFiles,
        private val profiles: ProfileStore,
        private val unlock: BackupUnlock,
        private val run: RestoreRun,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(RestoreState())
        private var file: ByteArray? = null
        private var work: Job? = null
        private var hasSeenRun = false

        val state: StateFlow<RestoreState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch { run.state.collect(::follow) }
        }

        /** A restore that still runs has to end first, because its end would look like the one of this file. */
        fun read(address: String) {
            if (run.state.value == RestoreRun.State.Running) {
                show(RestorePage.Restoring)
                return
            }
            run.forget()
            show(RestorePage.Reading)
            replaceWork {
                when (val content = files.read(address)) {
                    is FileContent.Bytes -> {
                        file = content.bytes
                        show(pageOf(content.bytes, password = null))
                    }

                    FileContent.TooLarge -> {
                        show(RestorePage.Unusable(FileProblem.NO_BACKUP))
                    }

                    FileContent.NotReadable -> {
                        show(RestorePage.Unusable(FileProblem.NOT_READ))
                    }
                }
            }
        }

        fun decrypt(password: String) {
            val content = file
            val asked = state.value.page as? RestorePage.Password
            if (content == null || asked == null || asked.isBusy) return
            show(RestorePage.Password(isBusy = true))
            replaceWork { show(pageOf(content, password)) }
        }

        /** The user has read what the restore replaces, and wants it. */
        fun restore() {
            val summary = state.value.page as? RestorePage.Summary ?: return
            if (summary.isBusy) return
            show(summary.copy(isBusy = true, refusal = null))
            replaceWork {
                val refusal = unlock.refusal()
                if (refusal == null) {
                    hasSeenRun = true
                    run.start(summary.backup)
                } else {
                    show(summary.copy(refusal = refusal))
                }
            }
        }

        fun reportNoPicker() {
            show(RestorePage.Unusable(FileProblem.NO_PICKER))
        }

        /** Does not stop a restore. If it fails, the sheet opens again. */
        fun close() {
            work?.cancel()
            file = null
            show(null)
            run.forget()
        }

        private suspend fun pageOf(
            content: ByteArray,
            password: String?,
        ): RestorePage =
            when (val opened = backups.open(content, password)) {
                is OpenedBackup.Ready -> RestorePage.Summary(opened.backup, profiles.profiles.first().size)
                OpenedBackup.PasswordNeeded -> RestorePage.Password()
                OpenedBackup.NotDecrypted -> RestorePage.Password(isWrong = true)
                OpenedBackup.Unreadable -> RestorePage.Unusable(FileProblem.NO_BACKUP)
                OpenedBackup.TooNew -> RestorePage.Unusable(FileProblem.TOO_NEW)
            }

        // The start screen tells of a success too, so a screen that did not see the restore does not repeat it.
        private fun follow(run: RestoreRun.State) {
            when (run) {
                RestoreRun.State.Idle -> {
                    return
                }

                RestoreRun.State.Running -> {
                    if (!hasSeenRun) show(RestorePage.Restoring)
                    hasSeenRun = true
                }

                RestoreRun.State.Failed -> {
                    show(RestorePage.Failed)
                }

                is RestoreRun.State.Done -> {
                    if (hasSeenRun) finish(run.profiles)
                }
            }
        }

        private fun finish(profiles: Int) {
            mutableState.update { state ->
                RestoreState(page = state.page?.let { RestorePage.Done(profiles) }, hasNewProfiles = profiles > 0)
            }
        }

        private fun show(page: RestorePage?) {
            mutableState.update { it.copy(page = page) }
        }

        private fun replaceWork(next: suspend () -> Unit) {
            work?.cancel()
            work = viewModelScope.launch { next() }
        }
    }
