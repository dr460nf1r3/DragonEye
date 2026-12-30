package org.dr460nf1r3.dragoneye.feature.settings.backup

/** What the sheet for a new backup needs from its view model. */
internal data class CreateCalls(
    val fileName: () -> String,
    val onOpen: () -> Unit,
    val onCreate: (String?) -> Unit,
    val onOpenPicker: () -> Unit,
    val onNoPicker: () -> Unit,
    val onSave: (String) -> Unit,
    val onClose: () -> Unit,
)

internal fun CreateBackupViewModel.calls(): CreateCalls =
    CreateCalls(
        fileName = ::fileName,
        onOpen = ::open,
        onCreate = ::create,
        onOpenPicker = ::keepPickerOpen,
        onNoPicker = ::reportNoPicker,
        onSave = ::save,
        onClose = ::close,
    )
