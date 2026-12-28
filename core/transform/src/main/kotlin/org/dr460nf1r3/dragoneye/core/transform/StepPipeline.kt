package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.SerializationException
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

// More rows than this do not fit into the memory of a phone together with the results of the other panels.
internal const val MAX_ROWS: Int = 200_000

/**
 * Applies the transformations in their order.
 * Ported from packages/grafana-data/src/transformations/transformDataFrame.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class StepPipeline(
    private val readers: Map<String, StepReader>,
    private val maxRows: Int = MAX_ROWS,
) : PanelTransformer {
    override fun missingIn(transformations: List<Transformation>): List<String> =
        transformations.mapNotNull { it.id.takeUnless(readers::containsKey) }.distinct()

    override fun transform(
        data: PanelData,
        transformations: List<Transformation>,
        zones: Zones,
    ): Outcome<PanelData> {
        val unsupported = missingIn(transformations)
        return if (unsupported.isEmpty()) {
            transformations.fold(Outcome.Success(data) as Outcome<PanelData>) { outcome, transformation ->
                when (outcome) {
                    is Outcome.Failure -> outcome
                    is Outcome.Success -> transformed(outcome.value, transformation, zones)
                }
            }
        } else {
            Outcome.Success(data.copy(unsupportedTransformations = unsupported))
        }
    }

    private fun transformed(
        data: PanelData,
        transformation: Transformation,
        zones: Zones,
    ): Outcome<PanelData> =
        try {
            val frames = applied(data.frames, transformation, zones)
            if (frames.sumOf(Frame::rows) > maxRows) {
                Outcome.Failure(StackError.TooManyRows(maxRows))
            } else {
                Outcome.Success(data.copy(frames = frames))
            }
        } catch (_: TooManyRowsProblem) {
            Outcome.Failure(StackError.TooManyRows(maxRows))
        } catch (problem: TransformationProblem) {
            Outcome.Failure(StackError.TransformationFailed(id = transformation.id, reason = problem.message))
        } catch (problem: SlowRegexException) {
            Outcome.Failure(StackError.TransformationFailed(id = transformation.id, reason = problem.message))
        } catch (problem: SerializationException) {
            Outcome.Failure(StackError.TransformationFailed(id = transformation.id, reason = problem.message))
        }

    // The frames that the filter leaves out come back to the place of the first one.
    private fun applied(
        frames: List<Frame>,
        transformation: Transformation,
        zones: Zones,
    ): List<Frame> {
        val isChanged = frameFilterOf(transformation.filter)
        val changed =
            readers.getValue(transformation.id).read(transformation.options).apply(frames.filter(isChanged), zones)
        val kept = frames.filterNot(isChanged)
        val place = frames.indexOfFirst { !isChanged(it) }.coerceIn(0..changed.size)
        return changed.take(place) + kept + changed.drop(place)
    }
}

internal val Frame.rows: Int get() = fields.firstOrNull()?.run { column.size } ?: 0
