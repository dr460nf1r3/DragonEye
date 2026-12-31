package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.panel.severity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.util.Locale

/**
 * One value of a stat panel as [PanelChart] shows it. The [name] or the [text] is null if the panel does not show it,
 * and the [severity] if the value has no threshold.
 */
public data class ShownValue(
    val name: String?,
    val text: String?,
    val severity: Severity?,
)

/**
 * The values of a stat panel for a place that cannot draw it. Another panel has none. Such a place has no notices, so a
 * missing transformation and a regular expression without an effect are errors.
 */
public fun PanelReading.shownValues(locale: Locale = Locale.getDefault()): Outcome<List<ShownValue>> =
    checked { refused ->
        (panel.content as? PanelContent.Stat)?.let { valuesOf(it, Region(locale, zone), refused) }.orEmpty()
    }

/** The [result], unless the panel has a problem that the app shows as a notice. */
internal fun <T> PanelReading.checked(result: (RefusedExpressions) -> T): Outcome<T> {
    val missing = data.unsupportedTransformations
    if (missing.isNotEmpty()) return Outcome.Failure(StackError.TransformationsMissing(missing))
    val refused = RefusedExpressions(data.refusedRegexes)
    val shown = result(refused)
    val problem = refused.all.firstOrNull()
    return if (problem == null) {
        Outcome.Success(shown)
    } else {
        Outcome.Failure(StackError.RegexRefused(problem.expression, problem.isSlow))
    }
}

private fun PanelReading.valuesOf(
    content: PanelContent.Stat,
    region: Region,
    refused: RefusedExpressions,
): List<ShownValue> {
    val values =
        reducedValues(panelFields(panel = panel, data = data, region = region, refused = refused), content.reduce)
    val hasName = content.textMode.hasName(values.size, isNamed = false)
    return values.map { value ->
        ShownValue(
            name = value.name.takeIf { hasName },
            text = value.display.text.takeIf { content.textMode.hasValue() },
            severity = value.severity?.takeIf { content.colorMode != ColorMode.NONE },
        )
    }
}
