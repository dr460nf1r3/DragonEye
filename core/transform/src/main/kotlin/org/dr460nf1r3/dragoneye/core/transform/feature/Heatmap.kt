package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.decodeFromJsonElement
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.transform.MAX_ROWS
import org.dr460nf1r3.dragoneye.core.transform.OPTIONS
import org.dr460nf1r3.dragoneye.core.transform.Step
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TooManyRowsProblem
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem

private const val HEATMAP_ID = "heatmap"

/**
 * Counts the values of all series in the cells of a heatmap.
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val HEATMAP: StepReader =
    StepReader { options ->
        val buckets = OPTIONS.decodeFromJsonElement<HeatmapBuckets>(options)
        val isKept = OPTIONS.decodeFromJsonElement<HeatmapStepOptions>(options).isOriginalKept
        Step { frames, _ -> listOf(heatmapCells(frames, buckets)) + if (isKept) frames else emptyList() }
    }

/** The heatmap panel gets the problem of a calculation as an outcome, like that of a transformation. */
internal inline fun <T> heatmapOutcome(calculate: () -> T): Outcome<T> =
    try {
        Outcome.Success(calculate())
    } catch (_: TooManyRowsProblem) {
        Outcome.Failure(StackError.TooManyRows(MAX_ROWS))
    } catch (problem: TransformationProblem) {
        Outcome.Failure(StackError.TransformationFailed(id = HEATMAP_ID, reason = problem.message))
    }
