package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.content
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.links.FieldLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** Makes one copy of each panel of a row for each value of its variable, and puts the values into the visible texts. */
internal class RepeatExpansion(
    private val values: Interpolation,
    private val section: SectionKey?,
    private val budget: CopyBudget,
    private val links: FieldLinks,
) {
    private val Panel.isRepeated: Boolean get() = repeat != null && values.variables.choicesOf(repeat) != null

    fun expand(
        panels: List<Panel>,
        copy: RepeatCopy,
    ): List<Panel> = placed(panels.associateWith { values.copiesOf(it.repeat, copy, budget) })

    private fun placed(copies: Map<Panel, List<RepeatCopy>>): List<Panel> {
        val positions =
            copies.mapValues { (panel, own) ->
                if (panel.isRepeated) panel.positionsOf(own.size) else listOf(panel.grid)
            }
        val offsets = offsetsOf(positions)
        return copies.flatMap { (panel, own) ->
            own.zip(positions.getValue(panel)) { copy, position ->
                copyOf(panel, copy).copy(grid = position.movedBy(offsets.getValue(panel)))
            }
        }
    }

    private fun copyOf(
        panel: Panel,
        copy: RepeatCopy,
    ): Panel {
        val local = values.within(copy.scope)
        return panel.copy(
            key = copy.keyOf(panel),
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
    ): FieldOptions =
        options.copy(
            displayName = options.displayName?.let(local::label),
            links =
                options.links?.map { links.resolved(it, local) },
        )

    private fun labelled(
        content: PanelContent,
        local: Interpolation,
    ): PanelContent =
        if (content is PanelContent.Text) {
            content.copy(content = local.content(content))
        } else {
            (content as? HeatmapContent)?.withBuckets(local::label) ?: content
        }
}

// The size of a bucket can be a variable of the dashboard.
private fun HeatmapContent.withBuckets(text: (String) -> String): HeatmapContent =
    copy(calculation = calculation?.run { copy(time = time.withText(text), values = values.withText(text)) })

private fun HeatmapContent.Buckets.withText(text: (String) -> String) = copy(value = value?.let(text))
