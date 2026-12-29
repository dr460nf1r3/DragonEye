package org.dr460nf1r3.dragoneye.core.transform.standard

/** The different values of a column: the first row of each, and for each row the place of its value. */
internal class Distinct private constructor(
    val firstRows: IntArray,
    val places: IntArray,
) {
    companion object {
        fun from(values: List<Any?>): Distinct {
            val firstRows = mutableListOf<Int>()
            val placeOf = HashMap<Any?, Int>()
            val places =
                IntArray(values.size) { row ->
                    placeOf.getOrPut(values[row]) { firstRows.size.also { firstRows += row } }
                }
            return Distinct(firstRows = firstRows.toIntArray(), places = places)
        }
    }
}
