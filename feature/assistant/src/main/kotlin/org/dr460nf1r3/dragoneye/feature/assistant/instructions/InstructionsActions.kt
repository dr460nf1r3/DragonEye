package org.dr460nf1r3.dragoneye.feature.assistant.instructions

internal data class InstructionsActions(
    val onBack: () -> Unit = {},
    val onChange: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRestore: () -> Unit = {},
)
