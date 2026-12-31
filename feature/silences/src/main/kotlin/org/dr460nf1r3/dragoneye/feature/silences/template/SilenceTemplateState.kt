package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.model.StackError

@Immutable
internal data class SilenceTemplateState(
    val template: SilenceTemplate,
    val isNew: Boolean,
    val problems: Set<TemplateProblem> = emptySet(),
    /** Why the last attempt to save did not work. */
    val error: StackError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
