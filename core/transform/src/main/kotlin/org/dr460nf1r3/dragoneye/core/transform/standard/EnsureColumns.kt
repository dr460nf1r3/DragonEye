package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val JOIN_ID = "joinByField"

/**
 * Joins the frames if all have a time field with the same name.
 * Ported from packages/grafana-data/src/transformations/transformers/ensureColumns.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun List<Frame>.withColumns(): List<Frame> {
    val names = map { frame -> frame.fields.find { it.column is Column.Times }?.name }.distinct()
    val name = names.singleOrNull()
    return if (size > 1 && name != null) joinedBy(Matcher.ByName(name)) else this
}

private fun List<Frame>.joinedBy(key: Matcher): List<Frame> {
    val joined = joinFrames(this, isKey = { field, frame -> key.matches(field, frame, this) })
    return listOfNotNull(joined?.copy(refId = dynamicRefId(JOIN_ID, this)))
}
