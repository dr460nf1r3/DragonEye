package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon

@Immutable
internal sealed interface MapSymbol {
    data object Disc : MapSymbol

    data object Square : MapSymbol

    /** The place where something is at this moment. */
    data object Target : MapSymbol

    data class Icon(
        val icon: SvgIcon,
    ) : MapSymbol
}
