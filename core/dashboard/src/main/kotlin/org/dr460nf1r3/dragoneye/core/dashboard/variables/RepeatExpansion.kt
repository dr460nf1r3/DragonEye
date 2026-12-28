package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ValueFormat
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkAddresses
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row

/** Makes one copy of a panel or a row for each value of its variable, and puts the values into the visible texts. */
internal class RepeatExpansion(
    private val values: Interpolation,
    private val addresses: LinkAddresses,
) {
    private val Panel.isRepeated: Boolean get() = repeat != null && values.choicesOf(repeat) != null

    fun expand(rows: List<Row>): List<Row> =
        rows.flatMap { row -> copiesOf(row.repeat, RepeatCopy()).map { copyOf(row, it) } }

    private fun copyOf(
        row: Row,
        copy: RepeatCopy,
    ): Row =
        row.copy(
            title = row.title?.let(values.with(scope = copy.scope)::label),
            panels = placed(row.panels.associateWith { copiesOf(it.repeat, copy) }),
        )

    private fun placed(copies: Map<Panel, List<RepeatCopy>>): List<Panel> {
        val positions =
            copies.mapValues { (panel, own) ->
                if (panel.isRepeated) panel.positionsOf(own.size) else listOf(panel.grid)
            }
        return copies.flatMap { (panel, own) ->
            val offset =
                positions.filterKeys { it.grid.y < panel.grid.y }.entries.sumOf { it.key.addedHeight(it.value) }
            own.zip(positions.getValue(panel)) { copy, position ->
                copyOf(panel, copy).copy(grid = position.copy(y = position.y + offset))
            }
        }
    }

    private fun copyOf(
        panel: Panel,
        copy: RepeatCopy,
    ): Panel {
        val local = values.with(scope = copy.scope)
        return panel.copy(
            key = PanelKey(panel.key.value + copy.suffix),
            title = local.label(panel.title),
            description = panel.description?.let(local::label),
            fields = labelled(panel.fields, local),
            scope = copy.scope,
            content = labelled(panel.content, local),
        )
    }

    // Grafana also shows a panel one time if its variable does not exist.
    private fun copiesOf(
        repeat: String?,
        parent: RepeatCopy,
    ): List<RepeatCopy> =
        repeat
            ?.let { name -> values.with(scope = parent.scope).choicesOf(name)?.map { parent.with(name, it) } }
            ?: listOf(parent)

    private fun labelled(
        fields: FieldRules,
        local: Interpolation,
    ): FieldRules =
        FieldRules(
            defaults = labelled(fields.defaults, local),
            overrides = fields.overrides.map { it.copy(options = labelled(it.options, local)) },
        )

    private fun labelled(
        options: FieldOptions,
        local: Interpolation,
    ): FieldOptions =
        options.copy(
            displayName = options.displayName?.let(local::label),
            links =
                options.links?.map { link ->
                    DataLink(
                        title = local.plain(link.title),
                        url = local.plain(link.url, ValueFormat.URIENCODE),
                        base = addresses.base,
                    )
                },
        )

    private fun labelled(
        content: PanelContent,
        local: Interpolation,
    ): PanelContent =
        if (content is PanelContent.Text) {
            content.copy(content = local.label(content.content))
        } else {
            (content as? HeatmapContent)?.withBuckets(local::label) ?: content
        }
}

// The size of a bucket can be a variable of the dashboard.
private fun HeatmapContent.withBuckets(text: (String) -> String): HeatmapContent =
    copy(calculation = calculation?.run { copy(time = time.withText(text), values = values.withText(text)) })

private fun HeatmapContent.Buckets.withText(text: (String) -> String) = copy(value = value?.let(text))
