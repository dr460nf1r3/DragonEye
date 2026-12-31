package org.dr460nf1r3.dragoneye.feature.silences.template

import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

internal data class TemplateListActions(
    /** Opens the form of a silence. It is empty for null. */
    val onCreate: (SilenceTemplate?) -> Unit = {},
    val onEdit: (SilenceTemplate) -> Unit = {},
    val onDelete: (SilenceTemplate) -> Unit = {},
    val onForgetError: () -> Unit = {},
    val onSignIn: () -> Unit = {},
)
