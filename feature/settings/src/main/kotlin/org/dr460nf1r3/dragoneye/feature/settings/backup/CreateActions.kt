package org.dr460nf1r3.dragoneye.feature.settings.backup

internal data class CreateActions(
    val onCreate: (String?) -> Unit = {},
    val onChoosePlace: () -> Unit = {},
    val onAgain: () -> Unit = {},
)
