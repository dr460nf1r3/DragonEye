package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.chart.mark.shownFrames
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import java.time.ZoneOffset
import java.util.Locale

/** The nodes that the tests of Grafana use: `makeNodesDataFrame` of `utils.ts`. */
internal fun nodesFrame(
    count: Int,
    vararg more: Field,
) = Frame(
    refId = "A",
    name = "nodes",
    fields =
        listOf(
            fieldOf("id", List(count) { "$it" }),
            fieldOf("title", List(count) { "service:$it" }),
            fieldOf("subtitle", List(count) { "service" }),
            fieldOf("arc__success", Column.Numbers(List(count) { 0.5 }), fixed("green")),
            fieldOf("arc__errors", Column.Numbers(List(count) { 0.5 }), fixed("red")),
            fieldOf("mainstat", Column.Numbers(List(count) { 0.1 })),
            fieldOf("secondarystat", Column.Numbers(List(count) { 2.0 })),
            fieldOf("color", Column.Numbers(List(count) { 0.5 }), continuous()),
            fieldOf("icon", List(count) { "database" }),
            fieldOf("noderadius", Column.Numbers(List(count) { 40.0 })),
        ) + more,
)

/** The edges of `makeEdgesDataFrame` of `utils.ts`. */
internal fun edgesFrame(
    vararg ends: Pair<String, String>,
    stat: Double? = null,
) = Frame(
    refId = "B",
    name = "edges",
    fields =
        listOf(
            fieldOf("id", ends.map { (source, target) -> "$source--$target" }),
            fieldOf("source", ends.map { it.first }),
            fieldOf("target", ends.map { it.second }),
            fieldOf("mainstat", Column.Numbers(ends.map { stat })),
            fieldOf("secondarystat", Column.Numbers(ends.map { stat })),
        ),
)

internal fun shownFramesOf(vararg frames: Frame): List<ShownFrame> =
    shownFrames(panel = panelOf(NodeGraphContent()), data = dataOf(*frames), locale = Locale.US, zone = ZoneOffset.UTC)

internal fun resultOf(
    vararg frames: Frame,
    content: NodeGraphContent = NodeGraphContent(),
): GraphResult = graphOf(shownFramesOf(*frames), content)

private fun fixed(color: String) = FieldOptions(color = FieldColor(mode = "fixed", fixed = color))

private fun continuous() = FieldOptions(color = FieldColor("continuous-GrYlRd", null))
