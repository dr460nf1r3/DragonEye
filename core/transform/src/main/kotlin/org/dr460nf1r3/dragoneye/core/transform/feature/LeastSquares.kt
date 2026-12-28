package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlin.math.abs

// A smaller pivot than this part of the number of points is a rounding error, so the equations have no single solution.
private const val SMALLEST_PIVOT = 1e-12

/**
 * The line with the smallest sum of the squared distances. It is NaN if all points have the same x.
 *
 * Grafana uses the packages `ml-regression-simple-linear` and `ml-regression-polynomial` of npm for the fits of this
 * file. This is an own implementation of the known method and not a port of them.
 */
internal fun lineThrough(points: List<Pair<Double, Double>>): (Double) -> Double {
    val meanX = points.map { it.first }.average()
    val meanY = points.map { it.second }.average()
    val slope =
        points.sumOf { (x, y) -> (x - meanX) * (y - meanY) } / points.sumOf { (x, _) -> (x - meanX) * (x - meanX) }
    return { x -> meanY + slope * (x - meanX) }
}

/**
 * The polynomial with the smallest sum of the squared distances, or null if there are fewer different x than it needs.
 *
 * It is a sum of Chebyshev polynomials of the x between -1 and 1. The powers of a time in milliseconds are too large
 * for the equations, and their solution would be wrong for a high degree.
 */
internal fun polynomialThrough(
    points: List<Pair<Double, Double>>,
    degree: Int,
): ((Double) -> Double)? {
    if (points.isEmpty()) return null
    val first = points.minOf { it.first }
    val radius = (points.maxOf { it.first } - first) / 2
    val scaled = { x: Double -> if (radius == 0.0) 0.0 else (x - first) / radius - 1 }
    val equations = Array(degree + 1) { DoubleArray(degree + 2) }
    points.forEach { (x, y) ->
        val terms = chebyshev(scaled(x), degree)
        equations.forEachIndexed { row, equation ->
            terms.forEachIndexed { column, term -> equation[column] += terms[row] * term }
            equation[degree + 1] += terms[row] * y
        }
    }
    val factors = solution(equations, smallest = points.size * SMALLEST_PIVOT)
    return factors?.let { { x -> chebyshev(scaled(x), degree).zip(it).sumOf { (term, factor) -> term * factor } } }
}

private fun chebyshev(
    x: Double,
    degree: Int,
): DoubleArray {
    val terms = DoubleArray(degree + 1) { 1.0 }
    if (degree > 0) terms[1] = x
    for (index in 2..degree) terms[index] = 2 * x * terms[index - 1] - terms[index - 2]
    return terms
}

// The method of Gauss. The last column of the equations is their right side. Null if one of them has no own meaning.
private fun solution(
    equations: Array<DoubleArray>,
    smallest: Double,
): DoubleArray? {
    equations.indices.forEach { step ->
        val pivot = (step..equations.lastIndex).maxBy { abs(equations[it][step]) }
        if (abs(equations[pivot][step]) <= smallest) return null
        equations[step] = equations[pivot].also { equations[pivot] = equations[step] }
        equations.indices.filter { it != step }.forEach { row -> equations[row].subtract(equations[step], step) }
    }
    return DoubleArray(equations.size) { equations[it].last() / equations[it][it] }
}

private fun DoubleArray.subtract(
    pivot: DoubleArray,
    step: Int,
) {
    val factor = this[step] / pivot[step]
    for (column in step..lastIndex) this[column] -= factor * pivot[column]
}
