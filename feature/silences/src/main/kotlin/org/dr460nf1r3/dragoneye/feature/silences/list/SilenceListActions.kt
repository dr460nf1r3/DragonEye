package org.dr460nf1r3.dragoneye.feature.silences.list

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

internal data class SilenceListActions(
    val onBack: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onCreate: () -> Unit = {},
    val onOpen: (Silence) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onExtend: (Silence, SilencePeriod) -> Unit = { _, _ -> },
    val onExpire: (Silence) -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onConsumeNotice: () -> Unit = {},
)
