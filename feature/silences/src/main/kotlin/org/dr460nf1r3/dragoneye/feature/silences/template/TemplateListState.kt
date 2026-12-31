package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.model.StackError

@Immutable
internal data class TemplateListState(
    val templates: List<SilenceTemplate> = emptyList(),
    /** Why the last deletion did not work. */
    val error: StackError? = null,
)
