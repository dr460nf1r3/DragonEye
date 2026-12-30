package org.dr460nf1r3.dragoneye.feature.settings.backup

internal data class BackupActions(
    val onCreate: () -> Unit = {},
    val onRestore: () -> Unit = {},
)
