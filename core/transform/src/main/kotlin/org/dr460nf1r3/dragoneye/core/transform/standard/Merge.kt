package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class Merge(
    val refId: String? = null,
)

/**
 * Puts all frames into one. Rows whose shared fields are equal become one row, if none of its values gets lost.
 * Frames without a shared field stay as they are.
 * Ported from packages/grafana-data/src/transformations/transformers/merge.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val MERGE =
    stepWith<Merge> { frames, _ ->
        val filled = frames.filter { it.fields.isNotEmpty() }
        when {
            frames.size <= 1 -> frames.withStaticRefId(refId)
            filled.isEmpty() -> frames.take(1).withStaticRefId(refId)
            else -> merged(filled)?.let { listOf(it.copy(refId = refId ?: dynamicRefId("merge", filled))) } ?: frames
        }
    }

private fun merged(frames: List<Frame>): Frame? {
    val tables = frames.map { frame -> frame.fields.associateBy(Field::name) }
    val shared = tables.map { it.keys }.reduce { names, others -> names intersect others }
    if (shared.isEmpty()) return null
    val names = tables.flatMap { it.keys }.distinct()
    val rows = MergedRows(names, shared).apply { tables.forEach(::add) }
    val fields =
        names.mapIndexed { index, name ->
            val sources = tables.mapNotNull { it[name] }
            val column = stacked(sources.map { it.column }).rowsAt(rows.sourcesOf(index))
            sources.first().run {
                copy(labels = emptyMap(), options = options.copy(displayName = null), column = column)
            }
        }
    return Frame(refId = "", name = null, fields = fields)
}
