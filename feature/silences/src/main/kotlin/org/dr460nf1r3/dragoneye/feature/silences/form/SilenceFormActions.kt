package org.dr460nf1r3.dragoneye.feature.silences.form

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

internal data class SilenceFormActions(
    val onChange: (SilenceForm) -> Unit = {},
    val onEndAfter: (SilencePeriod) -> Unit = {},
    val onSave: () -> Unit = {},
    val onSaveTemplate: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onOpenAlert: (Fingerprint) -> Unit = {},
)
