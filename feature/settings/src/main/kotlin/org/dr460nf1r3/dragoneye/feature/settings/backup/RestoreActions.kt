package org.dr460nf1r3.dragoneye.feature.settings.backup

internal data class RestoreActions(
    val onChooseFile: () -> Unit = {},
    val onDecrypt: (String) -> Unit = {},
    val onRestore: () -> Unit = {},
)

internal fun RestoreViewModel.actions(onChooseFile: () -> Unit): RestoreActions =
    RestoreActions(onChooseFile = onChooseFile, onDecrypt = ::decrypt, onRestore = ::restore)
