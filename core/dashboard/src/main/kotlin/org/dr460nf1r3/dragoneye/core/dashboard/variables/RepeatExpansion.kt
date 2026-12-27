package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row

/** Makes one copy of a panel or a row for each value of its variable, and puts the values into the visible texts. */
internal class RepeatExpansion(
    private val values: Interpolation,
) {
    fun expand(rows: List<Row>): List<Row> =
        rows.flatMap { row -> copiesOf(row.repeat, RepeatCopy()).map { copyOf(row, it) } }

    private fun copyOf(
        row: Row,
        copy: RepeatCopy,
    ): Row =
        row.copy(
            title = row.title?.let(values.within(copy.scope)::label),
            panels = row.panels.flatMap { panel -> copiesOf(panel.repeat, copy).map { copyOf(panel, it) } },
        )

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
            content = labelled(panel.content, local),
        )
    }

    // Grafana also shows a panel one time if its variable does not exist or has no value.
    private fun copiesOf(
        repeat: String?,
        parent: RepeatCopy,
    ): List<RepeatCopy> =
        repeat
            ?.let { name -> values.within(parent.scope).optionsOf(name).map { parent.with(name, it) } }
            .orEmpty()
            .ifEmpty { listOf(parent) }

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
