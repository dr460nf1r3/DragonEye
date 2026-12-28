package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent

/** The types that `core:diagram` draws. */
internal fun diagramOf(
    type: String,
    options: JsonObject,
): PanelContent? =
    when (type) {
        "nodeGraph" -> nodeGraphOf(options)
        "canvas" -> canvasOf(options)
        "geomap" -> geomapOf(options)
        "flamegraph" -> FlameGraphContent(isGraphOnly = options.flag("showFlameGraphOnly") == true)
        "traces" -> TracesContent
        else -> null
    }
