package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget

/** Where a suggested annotation will be, with the names that the card shows. */
public sealed interface NamedTarget {
    public val target: AnnotationTarget

    public data class Panel(
        override val target: AnnotationTarget.OfPanel,
        val dashboard: String,
        val panel: String,
        /** Null if no screen has the form for it. */
        val place: PanelPlace? = null,
    ) : NamedTarget

    public data class Dashboard(
        override val target: AnnotationTarget.OfDashboard,
        val dashboard: String,
    ) : NamedTarget

    public data object Organisation : NamedTarget {
        override val target: AnnotationTarget.Organisation
            get() = AnnotationTarget.Organisation
    }
}
