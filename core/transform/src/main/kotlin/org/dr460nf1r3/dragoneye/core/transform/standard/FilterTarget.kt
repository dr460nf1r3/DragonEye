package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows

/** The one frame that a filter of a table changes, or the frames in one of its rows. */
@Serializable
internal data class FilterTarget(
    val frameIndex: Int = 0,
    val refId: String? = null,
    val parentIndex: Int? = null,
    val parentKey: String? = null,
)

internal fun FilterTarget.isFor(
    frame: Frame,
    index: Int,
): Boolean = index == frameIndex && (refId == null || refId == frame.refId)

/** After a refresh, another row can be at the place of the [parent]. */
internal fun FilterTarget.isForRow(
    frame: Frame,
    parent: Int,
): Boolean = parent < frame.rows && (parentKey == null || parentKey == rowIdentity(frame, parent))

/**
 * The values of a row as `JSON.stringify` writes them.
 * Ported from packages/grafana-data/src/transformations/frameIdentity.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun rowIdentity(
    frame: Frame,
    row: Int,
): String =
    frame.fields
        .filterNot { it.column is Column.Nested }
        .joinToString(separator = ",", prefix = "[", postfix = "]") { it.column.cellAt(row).asJson() }

private fun CellValue.asJson(): String =
    when (this) {
        is CellValue.Text -> JsonPrimitive(value).toString()
        is CellValue.Number -> plainText().takeIf { value.isFinite() }
        is CellValue.Time, is CellValue.Flag -> plainText()
        is CellValue.Nested, is CellValue.Several, CellValue.Missing -> null
    } ?: "null"
