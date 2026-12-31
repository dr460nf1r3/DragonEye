package org.dr460nf1r3.dragoneye.feature.silences.list

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.silences.template.TemplateListActions

internal data class SilenceListActions(
    val onBack: () -> Unit = {},
    val common: CommonLinks = CommonLinks(),
    val templates: TemplateListActions = TemplateListActions(),
    val onSaveTemplate: (Silence) -> Unit = {},
    val onOpen: (Silence) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onExtend: (Silence, SilencePeriod) -> Unit = { _, _ -> },
    val onExpire: (Silence) -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onConsumeNotice: () -> Unit = {},
)
