package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.geo.Gazetteer
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFiles
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Adds what a table of places knows about the names in a field.
 * Ported from public/app/features/transformers/lookupGazetteer/fieldLookup.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val FIELD_LOOKUP: StepReader =
    stepWith<FieldLookupOptions> { frames, zones ->
        val path = GeoFiles.gazetteerPath(gazetteer)
        val table =
            zones.tables[path]?.let(GeoFiles::gazetteer) ?: throw TransformationProblem("No table of places in “$path”")
        val matcher = Matcher.ByName(lookupField.orEmpty())
        frames.map { frame ->
            val fields =
                frame.fields.flatMap { field ->
                    if (matcher.matches(field, frame, frames)) {
                        listOf(field) + table.partsFor(field.column)
                    } else {
                        listOf(
                            field,
                        )
                    }
                }
            frame.copy(fields = fields)
        }
    }

private fun Gazetteer.partsFor(names: Column): List<Field> {
    checkSize(rows = names.size.toLong(), columns = fields.size)
    val rows = names.cells().map { name -> name.plainText()?.let(::rowOf) }
    return fields.map { field ->
        val cells = rows.map { row -> row?.let(field.column::cellAt) ?: CellValue.Missing }
        field.copy(column = columnOf(cells, field.column.type))
    }
}
