package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** Makes one copy of each panel of a row for each value of its variable, and puts the values into the visible texts. */
internal class RepeatExpansion(
    private val values: Interpolation,
    private val section: SectionKey?,
) {
    private val Panel.isRepeated: Boolean get() = repeat != null && values.variables.choicesOf(repeat) != null

    fun expand(
        panels: List<Panel>,
        copy: RepeatCopy,
    ): List<Panel> = placed(panels.associateWith { values.copiesOf(it.repeat, copy) })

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
        val local = values.within(copy.scope)
        return panel.copy(
            key = PanelKey(panel.key.value + copy.suffix),
            title = local.label(panel.title),
            description = panel.description?.let(local::label),
            fields = labelled(panel.fields, local),
            scope = copy.scope,
            section = section,
            content = labelled(panel.content, local),
        )
    }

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
    ): FieldOptions = options.copy(displayName = options.displayName?.let(local::label))

    private fun labelled(
        content: PanelContent,
        local: Interpolation,
    ): PanelContent =
        if (content is PanelContent.Text) content.copy(content = local.label(content.content)) else content
}
