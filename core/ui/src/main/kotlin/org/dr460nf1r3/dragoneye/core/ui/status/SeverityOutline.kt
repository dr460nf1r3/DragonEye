package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import org.dr460nf1r3.dragoneye.core.look.Severity

/** The shape of [StatusMark] for a drawing of its own. A change of the [severity] morphs it. */
@Composable
public fun rememberSeverityOutline(severity: Severity): (Size) -> Path {
    val outline = rememberMorphingOutline(severity.polygon)
    return outline::pathFor
}
