package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact

/** A call with the texts of its scene, so a card can show it for longer than the scene exists. */
@Immutable
internal data class ChosenCall(
    val path: List<String>,
    val name: String,
    val facts: List<PlaneFact>,
)
