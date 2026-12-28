package org.dr460nf1r3.dragoneye.feature.settings.update

internal data class UpdateActions(
    val onChoose: (Boolean) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onOpenChanges: (ShownChanges) -> Unit = {},
    val onOpenPage: (String) -> Unit = {},
)
