package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.backup.Backups
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/**
 * Makes the backup before the picker opens. The password is thus gone by then, and an error while the app collects the
 * data leaves no empty file.
 */
@HiltViewModel
class CreateBackupViewModel
    @Inject
    constructor(
        private val backups: Backups,
        private val files: BackupFiles,
        private val profiles: ProfileStore,
        private val unlock: BackupUnlock,
        private val date: BackupDate,
    ) : ViewModel() {
        private val mutablePage = MutableStateFlow<CreatePage?>(null)
        private var file: ByteArray? = null
        private var work: Job? = null

        /** Null while the sheet is closed. */
        val page: StateFlow<CreatePage?> = mutablePage.asStateFlow()

        fun open() {
            work = viewModelScope.launch { mutablePage.value = CreatePage.Form(profiles.profiles.first().size) }
        }

        /** Without a [password], anybody with the file can use the logins. */
        fun create(password: String?) {
            val form = page.value as? CreatePage.Form ?: return
            if (form.isBusy) return
            mutablePage.value = form.copy(isBusy = true, problem = null)
            work = viewModelScope.launch { mutablePage.value = make(form, password) }
        }

        private suspend fun make(
            form: CreatePage.Form,
            password: String?,
        ): CreatePage {
            val refusal = unlock.refusal()
            return if (refusal == null) {
                when (val made = backups.create(password)) {
                    is Outcome.Failure -> {
                        form.copy(problem = CreateProblem.NotCreated)
                    }

                    is Outcome.Success -> {
                        file = made.value
                        CreatePage.Ready(isEncrypted = password != null, isPickerDue = true)
                    }
                }
            } else {
                form.copy(problem = CreateProblem.Locked(refusal))
            }
        }

        fun fileName(): String = "dragoneye-${date.today()}.dragoneye"

        /** Call it when the picker has opened, because a new composition would otherwise open another one. */
        fun keepPickerOpen() {
            change { it.copy(isPickerDue = false) }
        }

        fun reportNoPicker() {
            change { it.copy(isPickerDue = false, problem = SaveProblem.NO_PICKER) }
        }

        /** The picker has already made the file at this [address], so something has to happen with it in each case. */
        fun save(address: String) {
            val content = file
            val ready = page.value as? CreatePage.Ready
            if (ready?.isBusy == true) return
            mutablePage.value = ready?.copy(isPickerDue = false, isBusy = true, problem = null)
            viewModelScope.launch {
                withContext(NonCancellable) {
                    mutablePage.value =
                        if (content == null || ready == null) {
                            CreatePage.Lost(isFileLeft = !clean(address))
                        } else {
                            write(address, content, ready.isEncrypted)
                        }
                }
            }
        }

        private suspend fun write(
            address: String,
            content: ByteArray,
            isEncrypted: Boolean,
        ): CreatePage =
            when {
                files.write(address, content) -> {
                    file = null
                    CreatePage.Done(isEncrypted)
                }

                files.delete(address) -> {
                    CreatePage.Ready(isEncrypted, problem = SaveProblem.NOT_WRITTEN)
                }

                else -> {
                    CreatePage.Ready(isEncrypted, problem = SaveProblem.FILE_LEFT)
                }
            }

        // The user can choose a file that already has a content, and this process did not write to it.
        private suspend fun clean(address: String): Boolean {
            val found = files.read(address)
            val isEmpty = found is FileContent.Bytes && found.isEmpty()
            return if (isEmpty) files.delete(address) else found != FileContent.NotReadable
        }

        /** A write goes on, because it would otherwise leave an incomplete file. Its end opens the sheet again. */
        fun close() {
            val isWriting = (page.value as? CreatePage.Ready)?.isBusy == true
            mutablePage.value = null
            if (!isWriting) {
                work?.cancel()
                file = null
            }
        }

        private fun change(edit: (CreatePage.Ready) -> CreatePage) {
            (page.value as? CreatePage.Ready)?.let { mutablePage.value = edit(it) }
        }
    }
