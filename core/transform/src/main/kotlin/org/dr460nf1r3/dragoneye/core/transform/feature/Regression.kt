package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.standard.VALUE_NAME
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed
import org.dr460nf1r3.dragoneye.core.transform.stepWith
import kotlin.math.roundToLong

private const val LINEAR = "linear"
private const val POLYNOMIAL = "polynomial"
private const val MAX_DEGREE = 10
private const val FIRST_NAMED_DEGREE = 2
private val DEGREES =
    listOf("Quadratic", "Cubic", "Quartic", "Quintic", "Sextic", "Septic", "Octic", "Nonic", "Decic")

/**
 * Adds a frame with the trend of a field.
 * Ported from public/app/features/transformers/regression/regression.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val REGRESSION: StepReader =
    stepWith<RegressionOptions> { frames, _ ->
        val frame = frames.find { it.fieldNamed(yFieldName, frames) != null }
        val points = frame?.let { pointsOf(it, frames) }
        if (points == null || modelType !in setOf(LINEAR, POLYNOMIAL)) frames else frames + trendOf(points)
    }

private data class Points(
    val xField: Field,
    val yName: String,
    val all: List<Double>,
    val present: List<Pair<Double, Double>>,
)

private fun Frame.fieldNamed(
    name: String?,
    frames: List<Frame>,
): Field? = fields.find { name != null && Matcher.ByName(name).matches(it, this, frames) }

// Null if there is nothing to calculate with.
private fun RegressionOptions.pointsOf(
    frame: Frame,
    frames: List<Frame>,
): Points? {
    val xField =
        frame.fieldNamed(xFieldName, frames)
            ?: throw TransformationProblem("X and Y fields must be part of the same frame")
    val xs = xField.column.numbers()
    val yField = frame.fieldNamed(yFieldName, frames) ?: return null
    val present =
        xs.zip(yField.column.numbers()).mapNotNull { (x, y) ->
            if (x == null || y == null || y.isNaN()) null else x to y
        }
    return Points(
        xField = xField,
        yName = sourceName(yField, frame, frames),
        all = xs.filterNotNull(),
        present = present,
    ).takeIf { it.all.isNotEmpty() }
}

private fun RegressionOptions.trendOf(points: Points): Frame {
    if (predictionCount < 1) throw TransformationProblem("The number of points must be at least 1")
    checkSize(rows = predictionCount.toLong(), columns = 2)
    val first = points.all.min()
    val last = points.all.max()
    val step = (last - first) / (predictionCount - 1)
    val places = List(predictionCount - 1) { it * step + first } + last
    val start = if (points.xField.column is Column.Times) first else 0.0
    val predict = modelOf(points.present.map { (x, y) -> x - start to y })
    val title = title()
    val name = points.yName
    val xColumn =
        if (points.xField.column is Column.Times) {
            Column.Times(places.map(Double::roundToLong))
        } else {
            Column.Numbers(places)
        }
    val trend =
        Field(
            name = "$name predicted",
            labels = emptyMap(),
            displayName = if (name == VALUE_NAME) title else "$title $name",
            column = Column.Numbers(places.map { predict(it - start) }),
        )
    val x = fieldNamed(points.xField.name, xColumn)
    return Frame(refId = "", name = title, fields = listOf(x, trend))
}

private fun RegressionOptions.modelOf(points: List<Pair<Double, Double>>): (Double) -> Double =
    when {
        modelType == LINEAR -> {
            lineThrough(points)
        }

        degree !in 1..MAX_DEGREE -> {
            throw TransformationProblem("The degree must be from 1 to $MAX_DEGREE")
        }

        else -> {
            polynomialThrough(points, degree)
                ?: throw TransformationProblem("The degree is higher than the values permit")
        }
    }

private fun RegressionOptions.title(): String {
    val degreeName = DEGREES.getOrNull(degree - FIRST_NAMED_DEGREE)
    return when {
        modelType == LINEAR -> "Linear regression"
        degreeName == null -> "Polynomial regression"
        else -> "$degreeName polynomial regression"
    }
}
