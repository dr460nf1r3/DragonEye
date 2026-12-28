package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Renames each field whose name fits an expression.
 * Ported from packages/grafana-data/src/transformations/transformers/renameByRegex.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class RegexOptions(
    val regex: String = "(.*)",
    val renamePattern: String = "$1",
)

internal val RENAME_BY_REGEX: StepReader =
    stepWith<RegexOptions> { frames, _ -> renamed(frames) }

private fun RegexOptions.renamed(frames: List<Frame>): List<Frame> {
    val search =
        DashboardRegex.parse(regex)
            ?: throw TransformationProblem("'$regex' is not a valid regular expression.")
    return frames.map { frame ->
        frame.copy(
            fields =
                frame.fields.map { field ->
                    val name = NAMES_IN_FRAME(field, frame)
                    field.renamed(name.replacedBy(search, renamePattern).takeIf { search.finds(name) })
                },
        )
    }
}
