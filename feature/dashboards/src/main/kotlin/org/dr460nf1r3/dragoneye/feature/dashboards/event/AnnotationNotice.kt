package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The result of an action, which the screen shows once. */
@Immutable
internal sealed interface AnnotationNotice {
    data class Created(
        val id: Long,
    ) : AnnotationNotice

    data object Changed : AnnotationNotice

    data object Deleted : AnnotationNotice

    data class Failed(
        val error: StackError,
    ) : AnnotationNotice
}
