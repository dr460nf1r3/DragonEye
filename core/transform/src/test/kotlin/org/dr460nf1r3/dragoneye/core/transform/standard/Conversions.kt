package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import java.time.ZoneId
import java.time.ZoneOffset

/** The device is in the zone in which the tests of Grafana run. */
internal val EASTER = Zones(panel = ZoneOffset.UTC, device = ZoneId.of("Pacific/Easter"))

/** The field after a conversion to the [type], with [more] options in JSON. */
internal fun Field.convertedTo(
    type: String,
    more: String,
    zones: Zones,
): Field {
    val conversion = """{"targetField": "$name", "destinationType": "$type", $more}"""
    return listOf(frameOf(this))
        .after("convertFieldType", options = """{"conversions": [$conversion]}""", zones = zones)
        .single()
        .fields
        .single()
}
