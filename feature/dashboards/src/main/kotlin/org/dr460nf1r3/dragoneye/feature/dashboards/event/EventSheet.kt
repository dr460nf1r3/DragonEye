package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The sheet that is open over a chart. */
@Immutable
internal sealed interface EventSheet {
    /** True while the server works on a change. */
    val isBusy: Boolean

    data class Details(
        val events: List<ShownEvent>,
        /** The annotation that the user must confirm to delete. */
        val asked: ChartEvent.Annotation? = null,
        override val isBusy: Boolean = false,
        val error: StackError? = null,
    ) : EventSheet

    data class Form(
        /** Null for a new annotation. */
        val id: Long?,
        /** What the form starts with. */
        val draft: AnnotationDraft,
        val knownTags: List<String> = emptyList(),
        override val isBusy: Boolean = false,
        val error: StackError? = null,
    ) : EventSheet {
        /** To save again could add a second annotation. A change has the same result again, so it can repeat. */
        val isAnswerLost: Boolean get() = id == null && error == StackError.AnswerLost

        val isSaveable: Boolean get() = !isBusy && !isAnswerLost
    }
}
