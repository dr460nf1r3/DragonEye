package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable

/** One element of a drawing that the user can touch. The list has the same texts. The [note] is a second title. */
@Immutable
internal data class PlaneItem(
    val id: String,
    val title: String,
    val facts: List<PlaneFact>,
    val area: PlaneArea,
    val note: String = "",
)
