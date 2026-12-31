package org.dr460nf1r3.dragoneye.feature.silences.template

import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

internal data class SilenceTemplateActions(
    val onChange: (SilenceTemplate) -> Unit = {},
    val onSave: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onBack: () -> Unit = {},
)
